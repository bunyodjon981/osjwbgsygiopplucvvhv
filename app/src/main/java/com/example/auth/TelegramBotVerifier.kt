package com.example.auth

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

sealed interface TelegramVerifyState {
    data object Idle : TelegramVerifyState

    data class Starting(
        val sessionCode: String,
        val expectedPhoneDisplay: String,
        val remainingSeconds: Int
    ) : TelegramVerifyState

    data class Waiting(
        val sessionCode: String,
        val botUsername: String,
        val deepLinkUrl: String,
        val expectedPhoneDisplay: String,
        val remainingSeconds: Int,
        val openedTelegram: Boolean,
        val botRunning: Boolean,
        val botStartedInTelegram: Boolean,
        val phoneMismatchWarning: String? = null,
        val statusNote: String? = null
    ) : TelegramVerifyState

    data class Verified(
        val phoneDisplay: String,
        val telegramUserName: String? = null
    ) : TelegramVerifyState

    data class Expired(
        val message: String
    ) : TelegramVerifyState

    data class Error(
        val message: String
    ) : TelegramVerifyState
}

/**
 * Self-healing, Firebase-coordinated Telegram bot phone verification runner.
 * Works purely with Firebase Firestore + Telegram Bot API (zero external servers):
 *
 * - Persists `last_offset` and replied update IDs in SharedPreferences (and in Firestore
 *   when signed in) so the bot never gets stuck behind stale queued updates hours later.
 * - Uses a 15s Firestore leader lease (`/telegram_verify/coordinator`) so multiple users
 *   never collide on `getUpdates`, and if the leader finishes/crashes the next active phone
 *   takes over automatically.
 * - Stores only SHA-256 `phoneHash` in `/telegram_verify_sessions/{code}` (no raw phone PII).
 * - Never dies permanently after a transient failure: retries with bounded backoff across
 *   the 5-minute window and stops cleanly the instant verification completes or cancels.
 */
object TelegramBotVerifier {

    private const val TAG = "TelegramVerifier"
    const val SESSION_DURATION_SECONDS = 300 // 5 daqiqa
    private const val SESSION_DURATION_MS = SESSION_DURATION_SECONDS * 1000L
    private const val STALE_UPDATE_AGE_SECONDS = 360L
    private const val API_BASE = "https://api.telegram.org/bot"
    private const val CODE_ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789"
    private const val CODE_LENGTH = 12
    private const val USERNAME_CACHE_TTL_MS = 10 * 60 * 1000L
    private const val PREFS_NAME = "borrason_tg_verifier"
    private const val KEY_LAST_OFFSET = "last_offset"
    private const val KEY_REPLIED_IDS = "replied_update_ids"
    private const val MAX_REPLIED_IDS = 180

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionMutex = Mutex()
    private val random = SecureRandom()

    private val _state = MutableStateFlow<TelegramVerifyState>(TelegramVerifyState.Idle)
    val state: StateFlow<TelegramVerifyState> = _state.asStateFlow()

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var activeSession: ActiveSession? = null

    @Volatile
    private var cachedBotUsername: String? = null

    @Volatile
    private var cachedBotUsernameAtMs: Long = 0L

    @Volatile
    private var cachedBotUsernameToken: String? = null

    @Volatile
    private var runtimeTokenOverride: String? = null

    @Volatile
    private var persistentOffset: Long = 0L

    private val persistentRepliedIds = LinkedHashSet<Long>()

    private var runnerJob: Job? = null
    private var countdownJob: Job? = null
    private var sessionWatchJob: Job? = null

    @Volatile
    private var immediatePollSignal = false

    private class ActiveSession(
        val sessionCode: String,
        val expectedPhoneDisplay: String,
        val expectedDigits: String,
        val phoneHash: String,
        val language: AppLanguage,
        val startedAtMs: Long,
        val expiresAtMs: Long,
        var botUsername: String = "",
        var deepLinkUrl: String = "",
        var openedTelegram: Boolean = false,
        var botStartedInTelegram: Boolean = false,
        var boundChatId: Long? = null,
        var phoneMismatchWarning: String? = null,
        var statusNote: String? = null,
        var lastMismatchSentAtMs: Long = 0L,
        var firebaseRegistered: Boolean = false,
        var isLeader: Boolean = false
    )

    fun init(context: Context) {
        val appCtx = context.applicationContext
        TelegramFirebaseCoordinator.init(appCtx)
        if (prefs == null) {
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            persistentOffset = max(0L, sp.getLong(KEY_LAST_OFFSET, 0L))
            val savedIds = sp.getString(KEY_REPLIED_IDS, "").orEmpty()
            if (savedIds.isNotBlank()) {
                synchronized(persistentRepliedIds) {
                    savedIds.split(",").mapNotNull { it.toLongOrNull() }.forEach {
                        persistentRepliedIds.add(it)
                    }
                }
            }
        }
    }

    private fun recordOffset(offset: Long) {
        if (offset <= persistentOffset) return
        persistentOffset = offset
        prefs?.edit()?.putLong(KEY_LAST_OFFSET, offset)?.apply()
    }

    private fun markUpdateReplied(updateId: Long): Boolean {
        synchronized(persistentRepliedIds) {
            if (!persistentRepliedIds.add(updateId)) return false
            while (persistentRepliedIds.size > MAX_REPLIED_IDS) {
                val first = persistentRepliedIds.firstOrNull() ?: break
                persistentRepliedIds.remove(first)
            }
            val serialized = persistentRepliedIds.joinToString(",")
            prefs?.edit()?.putString(KEY_REPLIED_IDS, serialized)?.apply()
            return true
        }
    }

    private fun isValidTokenFormat(token: String): Boolean {
        val clean = token.trim()
        return clean.isNotBlank() &&
            !clean.startsWith("YOUR_", ignoreCase = true) &&
            clean.contains(":") &&
            clean.length >= 20
    }

    private fun readBotToken(): String {
        val override = runtimeTokenOverride?.trim().orEmpty()
        if (isValidTokenFormat(override)) return override

        val secretToken = BuildConfig.TELEGRAM_BOT_TOKEN.trim()
        if (isValidTokenFormat(secretToken)) return secretToken

        val fileToken = BuildConfig.TELEGRAM_BOT_FILE_TOKEN.trim()
        if (isValidTokenFormat(fileToken)) return fileToken

        return ""
    }

    fun isTokenConfigured(): Boolean = isValidTokenFormat(readBotToken())

    fun isUsingAdminOverride(): Boolean = isValidTokenFormat(runtimeTokenOverride.orEmpty())

    fun activeBotUsername(): String? = cachedBotUsername

    fun setRuntimeConfig(token: String?, username: String?) {
        val cleanToken = token?.trim().orEmpty()
        val cleanUser = username?.trim()?.removePrefix("@").orEmpty()
        if (isValidTokenFormat(cleanToken)) {
            val changed = runtimeTokenOverride != cleanToken
            runtimeTokenOverride = cleanToken
            if (cleanUser.isNotBlank()) {
                cachedBotUsername = cleanUser
                cachedBotUsernameToken = cleanToken
                cachedBotUsernameAtMs = System.currentTimeMillis()
            } else if (changed) {
                cachedBotUsername = null
                cachedBotUsernameToken = null
                cachedBotUsernameAtMs = 0L
            }
        } else {
            runtimeTokenOverride = null
            cachedBotUsername = null
            cachedBotUsernameToken = null
            cachedBotUsernameAtMs = 0L
        }
    }

    suspend fun verifyToken(rawToken: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = rawToken.trim()
        if (!isValidTokenFormat(clean)) {
            return@withContext Result.failure(IllegalArgumentException("Token formati noto'g'ri (masalan: 123456:ABC...)"))
        }
        val username = fetchBotUsername(clean)
        if (username.isNullOrBlank()) {
            Result.failure(IllegalStateException("Telegram bot tokeni noto'g'ri yoki internet aloqasi yo'q"))
        } else {
            Result.success(username)
        }
    }

    fun remainingSecondsNow(): Int {
        val session = activeSession ?: return 0
        val leftMs = session.expiresAtMs - System.currentTimeMillis()
        return max(0, ((leftMs + 999L) / 1000L).toInt())
    }

    fun startSession(phoneDisplay: String, language: AppLanguage) {
        scope.launch {
            var oldSession: ActiveSession? = null
            var newSession: ActiveSession? = null
            sessionMutex.withLock {
                oldSession = activeSession
                stopJobsLocked()

                if (!isTokenConfigured()) {
                    activeSession = null
                    _state.value = TelegramVerifyState.Error(missingTokenMessage(language))
                    return@withLock
                }

                val expectedDigits = normalizePhoneDigits(phoneDisplay)
                if (expectedDigits.length < 8) {
                    activeSession = null
                    _state.value = TelegramVerifyState.Error(invalidPhoneMessage(language))
                    return@withLock
                }

                val now = System.currentTimeMillis()
                val code = "br_${generateSecureCode()}"
                val session = ActiveSession(
                    sessionCode = code,
                    expectedPhoneDisplay = phoneDisplay.trim(),
                    expectedDigits = expectedDigits,
                    phoneHash = TelegramFirebaseCoordinator.sha256Hex(expectedDigits),
                    language = language,
                    startedAtMs = now,
                    expiresAtMs = now + SESSION_DURATION_MS
                )
                activeSession = session
                newSession = session
                _state.value = TelegramVerifyState.Starting(
                    sessionCode = code,
                    expectedPhoneDisplay = session.expectedPhoneDisplay,
                    remainingSeconds = SESSION_DURATION_SECONDS
                )

                startCountdownLocked(session)
                startRunnerLocked(session)
            }
            oldSession?.let { cleanupRemoteSession(it) }
            if (newSession != null && TelegramFirebaseCoordinator.isAvailable()) {
                val registered = TelegramFirebaseCoordinator.registerSession(
                    sessionCode = newSession.sessionCode,
                    expectedDigits = newSession.expectedDigits,
                    languageCode = newSession.language.code,
                    expiresAtMs = newSession.expiresAtMs
                )
                newSession.firebaseRegistered = registered
                if (registered && activeSession === newSession) {
                    attachSessionObserver(newSession)
                }
            }
        }
    }

    fun cancelSession() {
        scope.launch {
            val prev: ActiveSession?
            sessionMutex.withLock {
                prev = activeSession
                stopJobsLocked()
                activeSession = null
                _state.value = TelegramVerifyState.Idle
            }
            prev?.let { cleanupRemoteSession(it) }
        }
    }

    private suspend fun cleanupRemoteSession(session: ActiveSession) {
        if (session.isLeader) {
            session.isLeader = false
            TelegramFirebaseCoordinator.releaseLease(persistentOffset)
        }
        if (session.firebaseRegistered) {
            session.firebaseRegistered = false
            TelegramFirebaseCoordinator.deleteSession(session.sessionCode)
        }
    }

    fun markTelegramOpened() {
        val session = activeSession ?: return
        session.openedTelegram = true
        pushWaitingState(session, botRunning = runnerJob?.isActive == true)
    }

    fun triggerImmediateCheck() {
        immediatePollSignal = true
    }

    fun openTelegramBot(context: Context): Boolean {
        val session = activeSession ?: return false
        val username = session.botUsername.trim().removePrefix("@")
        if (username.isBlank()) return false

        session.openedTelegram = true
        pushWaitingState(session, botRunning = runnerJob?.isActive == true)

        val tgUri = Uri.parse("tg://resolve?domain=$username&start=${session.sessionCode}")
        val webUri = Uri.parse("https://t.me/$username?start=${session.sessionCode}")

        val openedNative = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, tgUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess

        if (openedNative) return true

        return runCatching {
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        }.isSuccess
    }

    private fun stopJobsLocked() {
        runnerJob?.cancel()
        runnerJob = null
        countdownJob?.cancel()
        countdownJob = null
        sessionWatchJob?.cancel()
        sessionWatchJob = null
    }

    private fun attachSessionObserver(session: ActiveSession) {
        val flow = TelegramFirebaseCoordinator.observeSession(session.sessionCode) ?: return
        sessionWatchJob?.cancel()
        sessionWatchJob = scope.launch {
            flow.collect { remote ->
                if (activeSession !== session || remote == null) return@collect
                session.botStartedInTelegram = session.botStartedInTelegram || remote.botStarted
                if (remote.boundChatId > 0L) session.boundChatId = remote.boundChatId
                if (remote.status == "verified") {
                    completeSessionVerified(session, remote.telegramUserName.takeIf { it.isNotBlank() })
                    return@collect
                }
                if (remote.mismatchWarning.isNotBlank()) {
                    session.phoneMismatchWarning = remote.mismatchWarning
                }
                pushWaitingState(session, botRunning = true)
            }
        }
    }

    private suspend fun completeSessionVerified(session: ActiveSession, telegramUserName: String?) {
        val shouldCleanup: Boolean
        sessionMutex.withLock {
            if (activeSession !== session) return
            stopJobsLocked()
            activeSession = null
            _state.value = TelegramVerifyState.Verified(
                phoneDisplay = session.expectedPhoneDisplay,
                telegramUserName = telegramUserName
            )
            shouldCleanup = true
        }
        if (shouldCleanup) {
            cleanupRemoteSession(session)
        }
    }

    private fun startCountdownLocked(session: ActiveSession) {
        countdownJob = scope.launch {
            while (isActive && activeSession === session) {
                val leftSec = remainingSecondsNow()
                if (leftSec <= 0) {
                    var expiredSession: ActiveSession? = null
                    sessionMutex.withLock {
                        if (activeSession === session) {
                            stopJobsLocked()
                            activeSession = null
                            expiredSession = session
                            _state.value = TelegramVerifyState.Expired(expiredMessage(session.language))
                        }
                    }
                    expiredSession?.let { cleanupRemoteSession(it) }
                    break
                }

                when (val current = _state.value) {
                    is TelegramVerifyState.Starting -> {
                        _state.value = current.copy(remainingSeconds = leftSec)
                    }
                    is TelegramVerifyState.Waiting -> {
                        _state.value = current.copy(
                            remainingSeconds = leftSec,
                            botRunning = current.botRunning
                        )
                    }
                    else -> Unit
                }
                delay(1000L)
            }
        }
    }

    private fun startRunnerLocked(session: ActiveSession) {
        runnerJob = scope.launch { runResilientSession(session) }
    }

    private suspend fun runResilientSession(session: ActiveSession) {
        val token = readBotToken()
        val cacheFresh = !cachedBotUsername.isNullOrBlank() &&
            cachedBotUsernameToken == token &&
            (System.currentTimeMillis() - cachedBotUsernameAtMs) < USERNAME_CACHE_TTL_MS

        var username: String? = if (cacheFresh) cachedBotUsername else null
        var connectFailures = 0

        // Self-healing getMe loop: never dies permanently on a temporary network glitch
        while (username.isNullOrBlank() && activeSession === session && System.currentTimeMillis() < session.expiresAtMs) {
            when (val meOutcome = fetchBotUsernameChecked(token)) {
                is GetMeOutcome.Ok -> username = meOutcome.username
                GetMeOutcome.InvalidToken -> {
                    sessionMutex.withLock {
                        if (activeSession === session) {
                            stopJobsLocked()
                            activeSession = null
                            _state.value = TelegramVerifyState.Error(botConnectErrorMessage(session.language))
                        }
                    }
                    cleanupRemoteSession(session)
                    return
                }
                GetMeOutcome.NetworkError -> {
                    connectFailures++
                    val backoff = min(4000L, 1000L * connectFailures)
                    delayWithWakeup(backoff)
                }
            }
        }

        if (activeSession !== session || username.isNullOrBlank()) return

        cachedBotUsername = username
        cachedBotUsernameToken = token
        cachedBotUsernameAtMs = System.currentTimeMillis()
        session.botUsername = username
        session.deepLinkUrl = "https://t.me/$username?start=${session.sessionCode}"
        pushWaitingState(session, botRunning = true)

        var forceTailRead = false
        var consecutiveNetworkErrors = 0
        var lastLeaseCheckMs = 0L
        var lastSessionsFetchMs = 0L
        var cachedRemoteSessions: List<RemoteVerifySession> = emptyList()

        while (activeSession === session && System.currentTimeMillis() < session.expiresAtMs) {
            val useFirebaseCoord = session.firebaseRegistered && TelegramFirebaseCoordinator.isAvailable()

            if (useFirebaseCoord) {
                val now = System.currentTimeMillis()
                if (!session.isLeader || now - lastLeaseCheckMs >= 4_000L) {
                    lastLeaseCheckMs = now
                    when (val lease = TelegramFirebaseCoordinator.tryAcquireOrRenewLease(persistentOffset)) {
                        is LeaseResult.Acquired -> {
                            session.isLeader = true
                            recordOffset(lease.sharedOffset)
                        }
                        is LeaseResult.NotLeader -> {
                            session.isLeader = false
                            recordOffset(lease.sharedOffset)
                            session.statusNote = null
                            pushWaitingState(session, botRunning = true)
                            delayWithWakeup(2200L)
                            continue
                        }
                    }
                }
                if (now - lastSessionsFetchMs >= 1_800L) {
                    lastSessionsFetchMs = now
                    cachedRemoteSessions = TelegramFirebaseCoordinator.fetchActiveWaitingSessions()
                }
            }

            val requestOffset: Long? = when {
                forceTailRead -> {
                    forceTailRead = false
                    -100L
                }
                persistentOffset > 0L -> persistentOffset
                else -> null
            }

            val pollResult = pollUpdatesOnce(token, requestOffset)
            when (pollResult) {
                is PollOutcome.Updates -> {
                    consecutiveNetworkErrors = 0
                    clearTransientStatusNote(session)
                    // Recover automatically if queue ever fills to 100 updates
                    if (pollResult.items.length() >= 100 && requestOffset != -100L) {
                        forceTailRead = true
                    }
                    val nextOffset = processUpdates(
                        token = token,
                        localSession = session,
                        remoteSessions = if (useFirebaseCoord) cachedRemoteSessions else emptyList(),
                        updates = pollResult.items
                    )
                    if (nextOffset != null && nextOffset > persistentOffset) {
                        recordOffset(nextOffset)
                        if (useFirebaseCoord && session.isLeader) {
                            TelegramFirebaseCoordinator.advanceSharedOffset(nextOffset)
                        }
                    }
                    if (activeSession !== session) break
                    pushWaitingState(session, botRunning = true)
                    delayWithWakeup(1000L)
                }

                PollOutcome.Conflict -> {
                    consecutiveNetworkErrors = 0
                    session.statusNote = sharedBotBusyNote(session.language)
                    pushWaitingState(session, botRunning = true)
                    delayWithWakeup(Random.nextLong(650L, 1450L))
                }

                is PollOutcome.RateLimited -> {
                    consecutiveNetworkErrors = 0
                    val waitMs = (pollResult.retryAfterSeconds.coerceIn(1, 15)) * 1000L
                    delayWithWakeup(waitMs)
                }

                PollOutcome.WebhookActive -> {
                    consecutiveNetworkErrors = 0
                    session.statusNote = webhookActiveNote(session.language)
                    pushWaitingState(session, botRunning = false)
                    delayWithWakeup(2800L)
                }

                PollOutcome.InvalidToken -> {
                    cachedBotUsername = null
                    cachedBotUsernameToken = null
                    cachedBotUsernameAtMs = 0L
                    sessionMutex.withLock {
                        if (activeSession === session) {
                            stopJobsLocked()
                            activeSession = null
                            _state.value = TelegramVerifyState.Error(botConnectErrorMessage(session.language))
                        }
                    }
                    cleanupRemoteSession(session)
                    return
                }

                PollOutcome.NetworkError -> {
                    consecutiveNetworkErrors++
                    if (consecutiveNetworkErrors >= 3) {
                        session.statusNote = networkRetryNote(session.language)
                        pushWaitingState(session, botRunning = false)
                    }
                    val backoff = min(4500L, 900L + consecutiveNetworkErrors * 700L)
                    delayWithWakeup(backoff)
                }
            }
        }
    }

    private fun clearTransientStatusNote(session: ActiveSession) {
        val note = session.statusNote ?: return
        if (note.contains("webhook", ignoreCase = true) ||
            note.contains("Tarmoq", ignoreCase = true) ||
            note.contains("network", ignoreCase = true) ||
            note.contains("сеть", ignoreCase = true) ||
            note.contains("шабака", ignoreCase = true) ||
            note.contains("navbat", ignoreCase = true) ||
            note.contains("очередь", ignoreCase = true) ||
            note.contains("навбат", ignoreCase = true) ||
            note.contains("concurrent", ignoreCase = true)
        ) {
            session.statusNote = null
        }
    }

    private suspend fun delayWithWakeup(totalMs: Long) {
        var elapsed = 0L
        val step = 150L
        while (elapsed < totalMs) {
            if (immediatePollSignal) {
                immediatePollSignal = false
                return
            }
            val chunk = min(step, totalMs - elapsed)
            delay(chunk)
            elapsed += chunk
        }
    }

    private suspend fun processUpdates(
        token: String,
        localSession: ActiveSession,
        remoteSessions: List<RemoteVerifySession>,
        updates: JSONArray
    ): Long? {
        val nowSec = System.currentTimeMillis() / 1000L
        var highestHandledOffset: Long? = null
        val isCoordinated = localSession.firebaseRegistered && localSession.isLeader
        var sawUnhandledFresh = false

        for (i in 0 until updates.length()) {
            val upd = updates.optJSONObject(i) ?: continue
            val updateId = upd.optLong("update_id", -1L)
            if (updateId < 0L) continue

            val msg = upd.optJSONObject("message")
            if (msg == null) {
                if (isCoordinated) highestHandledOffset = max(highestHandledOffset ?: 0L, updateId + 1L)
                continue
            }

            val msgDateSec = msg.optLong("date", nowSec)
            val ageSec = nowSec - msgDateSec

            // Drop very old (> 6 min) updates safely in both modes
            if (ageSec > STALE_UPDATE_AGE_SECONDS) {
                if (!sawUnhandledFresh || isCoordinated) {
                    highestHandledOffset = max(highestHandledOffset ?: 0L, updateId + 1L)
                }
                continue
            }

            val chat = msg.optJSONObject("chat") ?: continue
            val chatId = chat.optLong("id", 0L)
            if (chatId == 0L) continue
            val fromUser = msg.optJSONObject("from")
            val fromUserId = fromUser?.optLong("id", 0L) ?: 0L
            val fromFirstName = fromUser?.optString("first_name")?.takeIf { it.isNotBlank() }.orEmpty()

            val text = msg.optString("text", "").trim()
            if (text.startsWith("/start")) {
                val payload = text.substringAfter(" ", missingDelimiterValue = "").trim()
                if (payload == localSession.sessionCode) {
                    if (markUpdateReplied(updateId)) {
                        localSession.boundChatId = chatId
                        localSession.botStartedInTelegram = true
                        localSession.phoneMismatchWarning = null
                        localSession.statusNote = null
                        val sentOk = sendContactRequestMessage(token, chatId, localSession.language, localSession.expectedPhoneDisplay)
                        if (isCoordinated) {
                            TelegramFirebaseCoordinator.updateSession(
                                sessionCode = localSession.sessionCode,
                                status = "started",
                                botStarted = true,
                                boundChatId = chatId
                            )
                        }
                        if (!sentOk) localSession.statusNote = networkRetryNote(localSession.language)
                        pushWaitingState(localSession, botRunning = sentOk)
                    }
                    if (isCoordinated) highestHandledOffset = max(highestHandledOffset ?: 0L, updateId + 1L)
                    continue
                }

                // Coordinated leader also serves every other waiting user in Firebase
                val remoteMatch = remoteSessions.firstOrNull { it.sessionCode == payload }
                if (remoteMatch != null) {
                    if (markUpdateReplied(updateId)) {
                        val lang = AppLanguage.fromCode(remoteMatch.language)
                        sendContactRequestMessage(token, chatId, lang, "")
                        TelegramFirebaseCoordinator.updateSession(
                            sessionCode = remoteMatch.sessionCode,
                            status = "started",
                            botStarted = true,
                            boundChatId = chatId
                        )
                    }
                    highestHandledOffset = max(highestHandledOffset ?: 0L, updateId + 1L)
                    continue
                }

                if (!isCoordinated) sawUnhandledFresh = true
                if (isCoordinated) highestHandledOffset = max(highestHandledOffset ?: 0L, updateId + 1L)
                continue
            }

            val contact = msg.optJSONObject("contact")
            if (contact != null) {
                val contactUserId = contact.optLong("user_id", 0L)
                val sharedRawPhone = contact.optString("phone_number", "").trim()
                val sharedDigits = normalizePhoneDigits(sharedRawPhone)
                val formattedShared = if (sharedRawPhone.startsWith("+")) sharedRawPhone else "+$sharedDigits"
                val sharedHash = TelegramFirebaseCoordinator.sha256Hex(sharedDigits)

                // Check local session first
                if (localSession.boundChatId != null && localSession.boundChatId == chatId) {
                    if (markUpdateReplied(updateId)) {
                        if (contactUserId != 0L && fromUserId != 0L && contactUserId != fromUserId) {
                            val warn = ownContactRequiredMessage(localSession.language)
                            localSession.phoneMismatchWarning = warn
                            sendTextMessage(token, chatId, warn, removeKeyboard = false)
                            pushWaitingState(localSession, botRunning = true)
                        } else if (phonesMatch(localSession.expectedDigits, sharedDigits)) {
                            sendTextMessage(
                                token,
                                chatId,
                                verifiedBotMessage(localSession.language, localSession.expectedPhoneDisplay),
                                removeKeyboard = true
                            )
                            val nextOff = updateId + 1L
                            recordOffset(nextOff)
                            if (isCoordinated) {
                                TelegramFirebaseCoordinator.advanceSharedOffset(nextOff)
                                TelegramFirebaseCoordinator.updateSession(
                                    sessionCode = localSession.sessionCode,
                                    status = "verified",
                                    botStarted = true,
                                    boundChatId = chatId,
                                    telegramUserName = fromFirstName
                                )
                            }
                            completeSessionVerified(localSession, fromFirstName.takeIf { it.isNotBlank() })
                            return nextOff
                        } else {
                            val warning = mismatchMessage(localSession.language, formattedShared, localSession.expectedPhoneDisplay)
                            localSession.phoneMismatchWarning = warning
                            val nowMs = System.currentTimeMillis()
                            if (nowMs - localSession.lastMismatchSentAtMs > 2500L) {
                                localSession.lastMismatchSentAtMs = nowMs
                                sendTextMessage(token, chatId, warning, removeKeyboard = false)
                            }
                            pushWaitingState(localSession, botRunning = true)
                        }
                    }
                    if (isCoordinated) highestHandledOffset = max(highestHandledOffset ?: 0L, updateId + 1L)
                    continue
                }

                // Check remote sessions served by this leader
                val remoteTarget = remoteSessions.firstOrNull { it.boundChatId == chatId && it.boundChatId > 0L }
                if (remoteTarget != null) {
                    if (markUpdateReplied(updateId)) {
                        val lang = AppLanguage.fromCode(remoteTarget.language)
                        if (contactUserId != 0L && fromUserId != 0L && contactUserId != fromUserId) {
                            val warn = ownContactRequiredMessage(lang)
                            sendTextMessage(token, chatId, warn, removeKeyboard = false)
                            TelegramFirebaseCoordinator.updateSession(
                                sessionCode = remoteTarget.sessionCode,
                                status = "mismatch",
                                botStarted = true,
                                boundChatId = chatId,
                                mismatchWarning = warn
                            )
                        } else if (sharedDigits.length >= 8 && sharedHash == remoteTarget.phoneHash) {
                            sendTextMessage(token, chatId, verifiedBotMessage(lang, formattedShared), removeKeyboard = true)
                            TelegramFirebaseCoordinator.updateSession(
                                sessionCode = remoteTarget.sessionCode,
                                status = "verified",
                                botStarted = true,
                                boundChatId = chatId,
                                telegramUserName = fromFirstName
                            )
                        } else {
                            val warn = mismatchMessage(lang, formattedShared, "")
                            sendTextMessage(token, chatId, warn, removeKeyboard = false)
                            TelegramFirebaseCoordinator.updateSession(
                                sessionCode = remoteTarget.sessionCode,
                                status = "mismatch",
                                botStarted = true,
                                boundChatId = chatId,
                                mismatchWarning = warn
                            )
                        }
                    }
                    highestHandledOffset = max(highestHandledOffset ?: 0L, updateId + 1L)
                    continue
                }

                if (!isCoordinated) sawUnhandledFresh = true
            }
        }

        return highestHandledOffset
    }

    private fun pushWaitingState(session: ActiveSession, botRunning: Boolean) {
        if (activeSession !== session) return
        if (session.botUsername.isBlank()) return
        _state.value = TelegramVerifyState.Waiting(
            sessionCode = session.sessionCode,
            botUsername = session.botUsername,
            deepLinkUrl = session.deepLinkUrl,
            expectedPhoneDisplay = session.expectedPhoneDisplay,
            remainingSeconds = remainingSecondsNow(),
            openedTelegram = session.openedTelegram,
            botRunning = botRunning,
            botStartedInTelegram = session.botStartedInTelegram,
            phoneMismatchWarning = session.phoneMismatchWarning,
            statusNote = session.statusNote
        )
    }

    private fun generateSecureCode(): String = buildString(CODE_LENGTH) {
        repeat(CODE_LENGTH) {
            append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
        }
    }

    internal fun normalizePhoneDigits(raw: String): String {
        val d = raw.filter { it.isDigit() }
        return if (d.length == 11 && d.startsWith("8")) "7" + d.drop(1) else d
    }

    internal fun phonesMatch(expectedDigits: String, receivedDigits: String): Boolean {
        if (expectedDigits.length < 8 || receivedDigits.length < 8) return false
        return expectedDigits == receivedDigits
    }

    private sealed interface GetMeOutcome {
        data class Ok(val username: String) : GetMeOutcome
        data object InvalidToken : GetMeOutcome
        data object NetworkError : GetMeOutcome
    }

    private sealed interface PollOutcome {
        data class Updates(val items: JSONArray) : PollOutcome
        data object Conflict : PollOutcome
        data class RateLimited(val retryAfterSeconds: Int) : PollOutcome
        data object WebhookActive : PollOutcome
        data object InvalidToken : PollOutcome
        data object NetworkError : PollOutcome
    }

    private suspend fun fetchBotUsername(token: String): String? =
        (fetchBotUsernameChecked(token) as? GetMeOutcome.Ok)?.username

    private suspend fun fetchBotUsernameChecked(token: String): GetMeOutcome = withContext(Dispatchers.IO) {
        try {
            val conn = (URL("$API_BASE$token/getMe").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
            }
            try {
                val code = conn.responseCode
                if (code == 401 || code == 403 || code == 404) {
                    return@withContext GetMeOutcome.InvalidToken
                }
                if (code != 200) return@withContext GetMeOutcome.NetworkError
                val json = JSONObject(readStream(conn.inputStream))
                if (!json.optBoolean("ok", false)) return@withContext GetMeOutcome.InvalidToken
                val user = json.optJSONObject("result")?.optString("username")?.takeIf { it.isNotBlank() }
                    ?: return@withContext GetMeOutcome.NetworkError
                GetMeOutcome.Ok(user)
            } finally {
                conn.disconnect()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            GetMeOutcome.NetworkError
        }
    }

    private suspend fun pollUpdatesOnce(token: String, offset: Long?): PollOutcome = withContext(Dispatchers.IO) {
        try {
            val query = buildString {
                append("timeout=1&limit=100&allowed_updates=%5B%22message%22%5D")
                if (offset != null && offset != 0L) {
                    append("&offset=").append(offset)
                }
            }
            val conn = (URL("$API_BASE$token/getUpdates?$query").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 9000
            }
            try {
                val code = conn.responseCode
                if (code == 401 || code == 403 || code == 404) {
                    Log.w(TAG, "Telegram rejected token with HTTP $code")
                    return@withContext PollOutcome.InvalidToken
                }
                if (code == 409) {
                    val errText = runCatching { readStream(conn.errorStream) }.getOrDefault("")
                    return@withContext if (errText.contains("webhook", ignoreCase = true)) {
                        PollOutcome.WebhookActive
                    } else {
                        PollOutcome.Conflict
                    }
                }
                if (code == 429) {
                    val errText = runCatching { readStream(conn.errorStream) }.getOrDefault("")
                    val retrySec = runCatching {
                        JSONObject(errText).optJSONObject("parameters")?.optInt("retry_after", 3) ?: 3
                    }.getOrDefault(3)
                    return@withContext PollOutcome.RateLimited(retrySec)
                }
                if (code !in 200..299) {
                    return@withContext PollOutcome.NetworkError
                }
                val json = JSONObject(readStream(conn.inputStream))
                if (!json.optBoolean("ok", false)) return@withContext PollOutcome.NetworkError
                PollOutcome.Updates(json.optJSONArray("result") ?: JSONArray())
            } finally {
                conn.disconnect()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Poll failed: ${e.javaClass.simpleName}")
            PollOutcome.NetworkError
        }
    }

    private suspend fun sendContactRequestMessage(
        token: String,
        chatId: Long,
        lang: AppLanguage,
        expectedPhone: String
    ): Boolean {
        val text = askPhoneBotMessage(lang, expectedPhone)
        val buttonLabel = sendPhoneButtonLabel(lang)
        val keyboardButton = JSONObject().apply {
            put("text", buttonLabel)
            put("request_contact", true)
        }
        val replyMarkup = JSONObject().apply {
            put("keyboard", JSONArray().put(JSONArray().put(keyboardButton)))
            put("resize_keyboard", true)
            put("one_time_keyboard", false)
        }
        return postSendMessage(token, chatId, text, replyMarkup)
    }

    private suspend fun sendTextMessage(
        token: String,
        chatId: Long,
        text: String,
        removeKeyboard: Boolean
    ): Boolean {
        val replyMarkup = if (removeKeyboard) {
            JSONObject().put("remove_keyboard", true)
        } else null
        return postSendMessage(token, chatId, text, replyMarkup)
    }

    private suspend fun postSendMessage(
        token: String,
        chatId: Long,
        text: String,
        replyMarkup: JSONObject?
    ): Boolean = withContext(Dispatchers.IO) {
        val attempt = {
            runCatching {
                val payload = JSONObject().apply {
                    put("chat_id", chatId)
                    put("text", text)
                    if (replyMarkup != null) put("reply_markup", replyMarkup)
                }
                val conn = (URL("$API_BASE$token/sendMessage").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                try {
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(payload.toString())
                        writer.flush()
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        Log.w(TAG, "sendMessage failed HTTP $code")
                        false
                    } else {
                        true
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
        }
        if (attempt()) return@withContext true
        delay(450L)
        attempt()
    }

    private fun readStream(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }

    // --- Localized Bot Messages (UZ / TG / RU / EN) ---
    private fun askPhoneBotMessage(lang: AppLanguage, phone: String): String {
        val expectedLine = if (phone.isNotBlank()) "\n\nKutilayotgan raqam: $phone" else ""
        val expectedTg = if (phone.isNotBlank()) "\n\nРақами интизорӣ: $phone" else ""
        val expectedRu = if (phone.isNotBlank()) "\n\nОжидаемый номер: $phone" else ""
        val expectedEn = if (phone.isNotBlank()) "\n\nExpected number: $phone" else ""
        return when (lang) {
            AppLanguage.UZ -> "Assalomu alaykum! 👋\n\nБоррасон ilovasida raqamingizni tasdiqlash uchun pastdagi tugmani bosib telefon raqamingizni yuboring.$expectedLine"
            AppLanguage.TG -> "Ассалому алайкум! 👋\n\nБарои тасдиқи рақам дар барномаи Боррасон тугмаи поёниро пахш карда рақами телефони худро фиристед.$expectedTg"
            AppLanguage.RU -> "Здравствуйте! 👋\n\nЧтобы подтвердить номер в приложении Боррасон, нажмите кнопку ниже и отправьте свой номер телефона.$expectedRu"
            AppLanguage.EN -> "Hello! 👋\n\nTo verify your phone number in Боррасон, tap the button below to share your Telegram phone number.$expectedEn"
        }
    }

    private fun sendPhoneButtonLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "📱 Telefon raqamni yuborish"
        AppLanguage.TG -> "📱 Фиристодани рақами телефон"
        AppLanguage.RU -> "📱 Отправить номер телефона"
        AppLanguage.EN -> "📱 Share phone number"
    }

    private fun verifiedBotMessage(lang: AppLanguage, phone: String): String = when (lang) {
        AppLanguage.UZ -> "✅ Accountingiz tasdiqlandi!\n\nRaqam: $phone\nEndi ilovaga kirishingiz mumkin — qaytishingiz bilan avtomatik ochiladi."
        AppLanguage.TG -> "✅ Ҳисоби шумо тасдиқ шуд!\n\nРақам: $phone\nҲоло метавонед ба барнома ворид шавед — баъди баргаштан худкор кушода мешавад."
        AppLanguage.RU -> "✅ Ваш аккаунт подтверждён!\n\nНомер: $phone\nТеперь вы можете войти в приложение — оно откроется автоматически."
        AppLanguage.EN -> "✅ Your account is verified!\n\nNumber: $phone\nYou can return to the app now — it will open automatically."
    }

    private fun mismatchMessage(lang: AppLanguage, sharedPhone: String, expectedPhone: String): String {
        val expUz = if (expectedPhone.isNotBlank()) "\nIlovada kiritilgan: $expectedPhone" else ""
        val expTg = if (expectedPhone.isNotBlank()) "\nДар барнома: $expectedPhone" else ""
        val expRu = if (expectedPhone.isNotBlank()) "\nВведённый в приложении: $expectedPhone" else ""
        val expEn = if (expectedPhone.isNotBlank()) "\nEntered in app: $expectedPhone" else ""
        return when (lang) {
            AppLanguage.UZ -> "❌ Telefon raqam mos kelmadi.\n\nTelegram raqamingiz: $sharedPhone$expUz\n\nIltimos, ilovaga qaytib to'g'ri raqam kiriting yoki mos Telegram akkauntdan yuboring."
            AppLanguage.TG -> "❌ Рақами телефон мувофиқат накард.\n\nРақами Telegram: $sharedPhone$expTg\n\nЛутфан ба барнома баргашта рақами дурустро ворид кунед ё аз аккаунти мувофиқ фиристед."
            AppLanguage.RU -> "❌ Номер телефона не совпал.\n\nВаш номер Telegram: $sharedPhone$expRu\n\nВернитесь в приложение и измените номер или отправьте подходящий контакт."
            AppLanguage.EN -> "❌ Phone number does not match.\n\nYour Telegram number: $sharedPhone$expEn\n\nPlease return to the app to change your number or send the matching Telegram account."
        }
    }

    private fun ownContactRequiredMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "⚠️ Iltimos, boshqa odamning kontaktini emas, pastdagi tugma orqali o'zingizning telefon raqamingizni yuboring."
        AppLanguage.TG -> "⚠️ Лутфан рақами дигар касро не, балки тавассути тугмаи поён рақами худро фиристед."
        AppLanguage.RU -> "⚠️ Пожалуйста, отправьте именно свой номер телефона через кнопку ниже."
        AppLanguage.EN -> "⚠️ Please share your own phone number using the button below."
    }

    private fun missingTokenMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "Telegram bot tokeni sozlanmagan. Tokenni Admin panel → Botni sozlash bo'limida yoki Telegram bot/token faylida kiriting."
        AppLanguage.TG -> "Токени Telegram-бот танзим нашудааст. Онро дар Admin → Танзими бот ё файли Telegram bot/token ворид кунед."
        AppLanguage.RU -> "Токен Telegram-бота не настроен. Укажите его в Админ-панель → Настройка бота или в файле Telegram bot/token."
        AppLanguage.EN -> "Telegram bot token is not configured. Add it in Admin Panel → Bot Settings or Telegram bot/token."
    }

    private fun invalidPhoneMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "Telefon raqamni to'liq kiriting"
        AppLanguage.TG -> "Рақами телефонро пурра ворид кунед"
        AppLanguage.RU -> "Введите номер телефона полностью"
        AppLanguage.EN -> "Please enter a complete phone number"
    }

    private fun botConnectErrorMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "Telegram botga ulanib bo'lmadi. Tokenni tekshirib qayta urinib ko'ring."
        AppLanguage.TG -> "Ба Telegram-бот пайваст шудан нашуд. Токенро санҷида дубора кӯшиш кунед."
        AppLanguage.RU -> "Не удалось подключиться к Telegram-боту. Проверьте токен бота."
        AppLanguage.EN -> "Could not connect to Telegram bot. Please verify the bot token."
    }

    private fun expiredMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "5 daqiqalik tasdiqlash muddati tugadi. Bot to'xtatildi — raqam kiritishga qaytilmoqda."
        AppLanguage.TG -> "Муҳлати 5-дақиқаии тасдиқ ба охир расид. Бармегардем ба ворид кардани рақам."
        AppLanguage.RU -> "5-минутное время подтверждения истекло. Бот остановлен — возвращаемся к вводу номера."
        AppLanguage.EN -> "The 5-minute verification window expired. Returning to phone number entry."
    }

    private fun sharedBotBusyNote(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "Bot navbat bilan ishlayapti — xabaringiz avtomatik tekshirilmoqda..."
        AppLanguage.TG -> "Бот бо навбат кор мекунад — паёми шумо худкор санҷида мешавад..."
        AppLanguage.RU -> "Бот обрабатывает очередь — ваше подтверждение проверяется автоматически..."
        AppLanguage.EN -> "Bot is processing concurrent requests — checking automatically..."
    }

    private fun webhookActiveNote(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "Botda webhook faol — qayta ulanishga urinilmoqda..."
        AppLanguage.TG -> "Дар бот webhook фаъол аст — дубора кӯшиш шуда истодааст..."
        AppLanguage.RU -> "У бота активен webhook — повторная попытка..."
        AppLanguage.EN -> "Bot has an active webhook — retrying..."
    }

    private fun networkRetryNote(lang: AppLanguage): String = when (lang) {
        AppLanguage.UZ -> "Tarmoq aloqasi uzildi — botga qayta ulanmoqda..."
        AppLanguage.TG -> "Алоқаи шабака қатъ шуд — дубора пайваст шуда истодааст..."
        AppLanguage.RU -> "Проблема с сетью — повторное подключение к боту..."
        AppLanguage.EN -> "Network connection interrupted — reconnecting to bot..."
    }
}
