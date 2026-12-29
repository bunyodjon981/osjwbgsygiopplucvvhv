package com.example.auth

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import kotlin.math.max

data class RemoteVerifySession(
    val sessionCode: String = "",
    val userId: String = "",
    val phoneHash: String = "",
    val language: String = "uz",
    val status: String = "waiting",
    val botStarted: Boolean = false,
    val boundChatId: Long = 0L,
    val telegramUserName: String = "",
    val mismatchWarning: String = "",
    val expiresAtMs: Long = 0L
)

sealed interface LeaseResult {
    data class Acquired(val sharedOffset: Long) : LeaseResult
    data class NotLeader(val sharedOffset: Long) : LeaseResult
}

/**
 * Coordinates Telegram bot polling across multiple app instances using ONLY
 * Firebase Firestore (zero external servers, zero raw phone PII stored).
 *
 * - At most ONE active phone holds the 15s leader lease on `/telegram_verify/coordinator`.
 * - That leader polls Telegram using the persistent monotonic `lastOffset` and updates
 *   `/telegram_verify_sessions/{code}` docs for every active waiting user in real time.
 * - If the leader finishes, cancels, or disconnects, the lease expires in 15s and the next
 *   active phone automatically takes over — so the bot never dies permanently.
 */
object TelegramFirebaseCoordinator {
    private const val TAG = "TgFirebaseCoord"
    private const val COORD_COLLECTION = "telegram_verify"
    private const val COORD_DOC = "coordinator"
    private const val SESSIONS_COLLECTION = "telegram_verify_sessions"
    const val LEASE_TTL_MS = 15_000L

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    private fun getDb(): FirebaseFirestore? {
        val ctx = appContext ?: return null
        return runCatching {
            val dbId = ctx.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.getOrNull()
    }

    fun currentUid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    fun isAvailable(): Boolean = appContext != null && !currentUid().isNullOrBlank() && getDb() != null

    fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                val hex = (b.toInt() and 0xFF).toString(16)
                if (hex.length == 1) append('0')
                append(hex)
            }
        }
    }

    suspend fun registerSession(
        sessionCode: String,
        expectedDigits: String,
        languageCode: String,
        expiresAtMs: Long
    ): Boolean {
        val db = getDb() ?: return false
        val uid = currentUid() ?: return false
        return try {
            val payload = hashMapOf<String, Any>(
                "sessionCode" to sessionCode,
                "userId" to uid,
                "phoneHash" to sha256Hex(expectedDigits),
                "language" to languageCode.take(8).ifBlank { "uz" },
                "status" to "waiting",
                "botStarted" to false,
                "boundChatId" to 0L,
                "telegramUserName" to "",
                "mismatchWarning" to "",
                "expiresAtMs" to expiresAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(SESSIONS_COLLECTION).document(sessionCode).set(payload).await()
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "registerSession failed: ${e.message}")
            false
        }
    }

    fun observeSession(sessionCode: String): Flow<RemoteVerifySession?>? {
        val db = getDb() ?: return null
        return db.collection(SESSIONS_COLLECTION).document(sessionCode)
            .snapshots()
            .map<DocumentSnapshot, RemoteVerifySession?> { snap ->
                if (!snap.exists()) null else snap.toRemoteVerifySession()
            }
            .catch { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "observeSession error: ${err.message}")
            }
    }

    suspend fun fetchActiveWaitingSessions(): List<RemoteVerifySession> {
        val db = getDb() ?: return emptyList()
        val now = System.currentTimeMillis()
        return try {
            val snap = db.collection(SESSIONS_COLLECTION).get().await()
            snap.documents.mapNotNull { it.toRemoteVerifySession() }.filter { s ->
                s.expiresAtMs > now && s.status in setOf("waiting", "started", "mismatch")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "fetchActiveWaitingSessions failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun updateSession(
        sessionCode: String,
        status: String,
        botStarted: Boolean,
        boundChatId: Long,
        telegramUserName: String = "",
        mismatchWarning: String = ""
    ) {
        val db = getDb() ?: return
        try {
            db.collection(SESSIONS_COLLECTION).document(sessionCode).update(
                mapOf(
                    "status" to status,
                    "botStarted" to botStarted,
                    "boundChatId" to max(0L, boundChatId),
                    "telegramUserName" to telegramUserName.take(80),
                    "mismatchWarning" to mismatchWarning.take(280),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "updateSession failed: ${e.message}")
        }
    }

    suspend fun deleteSession(sessionCode: String) {
        val db = getDb() ?: return
        try {
            db.collection(SESSIONS_COLLECTION).document(sessionCode).delete().await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
        }
    }

    suspend fun tryAcquireOrRenewLease(localOffset: Long): LeaseResult {
        val db = getDb() ?: return LeaseResult.Acquired(localOffset)
        val uid = currentUid() ?: return LeaseResult.Acquired(localOffset)
        val ref = db.collection(COORD_COLLECTION).document(COORD_DOC)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val now = System.currentTimeMillis()
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        hashMapOf<String, Any>(
                            "leaseOwnerId" to uid,
                            "leaseExpiresAtMs" to (now + LEASE_TTL_MS),
                            "lastOffset" to max(0L, localOffset),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    LeaseResult.Acquired(max(0L, localOffset))
                } else {
                    val owner = snap.getString("leaseOwnerId").orEmpty()
                    val exp = snap.getLong("leaseExpiresAtMs") ?: 0L
                    val remoteOffset = snap.getLong("lastOffset") ?: 0L
                    val mergedOffset = max(remoteOffset, max(0L, localOffset))
                    if (owner == uid || exp <= now) {
                        tx.update(
                            ref,
                            mapOf(
                                "leaseOwnerId" to uid,
                                "leaseExpiresAtMs" to (now + LEASE_TTL_MS),
                                "lastOffset" to mergedOffset,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        LeaseResult.Acquired(mergedOffset)
                    } else {
                        LeaseResult.NotLeader(remoteOffset)
                    }
                }
            }.await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "tryAcquireOrRenewLease failed: ${e.message}")
            LeaseResult.NotLeader(localOffset)
        }
    }

    suspend fun advanceSharedOffset(newOffset: Long) {
        if (newOffset <= 0L) return
        val db = getDb() ?: return
        val uid = currentUid() ?: return
        val ref = db.collection(COORD_COLLECTION).document(COORD_DOC)
        try {
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction null
                val owner = snap.getString("leaseOwnerId").orEmpty()
                val remoteOffset = snap.getLong("lastOffset") ?: 0L
                if (owner == uid && newOffset > remoteOffset) {
                    tx.update(
                        ref,
                        mapOf(
                            "leaseOwnerId" to uid,
                            "leaseExpiresAtMs" to (System.currentTimeMillis() + LEASE_TTL_MS),
                            "lastOffset" to newOffset,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
        }
    }

    suspend fun releaseLease(lastOffset: Long) {
        val db = getDb() ?: return
        val uid = currentUid() ?: return
        val ref = db.collection(COORD_COLLECTION).document(COORD_DOC)
        try {
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction null
                val owner = snap.getString("leaseOwnerId").orEmpty()
                val remoteOffset = snap.getLong("lastOffset") ?: 0L
                if (owner == uid) {
                    tx.update(
                        ref,
                        mapOf(
                            "leaseOwnerId" to uid,
                            "leaseExpiresAtMs" to 0L,
                            "lastOffset" to max(remoteOffset, max(0L, lastOffset)),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
        }
    }

    private fun DocumentSnapshot.toRemoteVerifySession(): RemoteVerifySession? {
        val code = getString("sessionCode") ?: id
        if (code.isBlank()) return null
        return RemoteVerifySession(
            sessionCode = code,
            userId = getString("userId").orEmpty(),
            phoneHash = getString("phoneHash").orEmpty(),
            language = getString("language").orEmpty().ifBlank { "uz" },
            status = getString("status").orEmpty().ifBlank { "waiting" },
            botStarted = getBoolean("botStarted") ?: false,
            boundChatId = getLong("boundChatId") ?: 0L,
            telegramUserName = getString("telegramUserName").orEmpty(),
            mismatchWarning = getString("mismatchWarning").orEmpty(),
            expiresAtMs = getLong("expiresAtMs") ?: 0L
        )
    }
}
