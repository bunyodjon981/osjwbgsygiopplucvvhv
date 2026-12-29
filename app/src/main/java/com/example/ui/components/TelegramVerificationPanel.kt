package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.TelegramBotVerifier
import com.example.auth.TelegramVerifyState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow
import kotlinx.coroutines.delay
import java.util.Locale

private val TelegramBlue = Color(0xFF26A5E4)
private val TelegramBlueDark = Color(0xFF1D8EC6)
private val TelegramSoftBg = Color(0xFFEBF7FE)

@Composable
fun TelegramVerificationPanel(
    phoneDisplay: String,
    onVerified: (phone: String) -> Unit,
    onChangePhone: () -> Unit,
    onExpiredReturn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    val copy = remember(lang) { TelegramCopy.forLanguage(lang) }
    val verifyState by TelegramBotVerifier.state.collectAsStateWithLifecycle()

    // Start (or restart) a fresh 5-minute Telegram bot session for this phone number
    LaunchedEffect(phoneDisplay, lang) {
        TelegramBotVerifier.startSession(phoneDisplay = phoneDisplay, language = lang)
    }

    // Trigger immediate check whenever the user returns from Telegram to this app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                TelegramBotVerifier.triggerImmediateCheck()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Stop polling cleanly when leaving this screen
    DisposableEffect(Unit) {
        onDispose {
            TelegramBotVerifier.cancelSession()
        }
    }

    // Auto-complete login after animated success state
    LaunchedEffect(verifyState) {
        when (val st = verifyState) {
            is TelegramVerifyState.Verified -> {
                delay(1650L)
                onVerified(st.phoneDisplay)
            }
            is TelegramVerifyState.Expired -> {
                delay(1800L)
                onExpiredReturn()
            }
            else -> Unit
        }
    }

    AnimatedContent(
        targetState = when (verifyState) {
            is TelegramVerifyState.Verified -> "verified"
            is TelegramVerifyState.Expired -> "expired"
            is TelegramVerifyState.Error -> "error"
            is TelegramVerifyState.Waiting -> "waiting"
            else -> "starting"
        },
        transitionSpec = {
            (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(180))
        },
        label = "telegram_verify_stage",
        modifier = modifier.fillMaxWidth()
    ) { stage ->
        when (stage) {
            "verified" -> {
                val verified = verifyState as? TelegramVerifyState.Verified
                VerifiedSuccessView(
                    copy = copy,
                    phoneDisplay = verified?.phoneDisplay ?: phoneDisplay,
                    telegramName = verified?.telegramUserName
                )
            }

            "expired" -> {
                val msg = (verifyState as? TelegramVerifyState.Expired)?.message ?: copy.expiredTitle
                ExpiredNoticeView(copy = copy, message = msg, onBack = onExpiredReturn)
            }

            "error" -> {
                val msg = (verifyState as? TelegramVerifyState.Error)?.message ?: copy.retryLabel
                ErrorNoticeView(
                    copy = copy,
                    message = msg,
                    onRetry = { TelegramBotVerifier.startSession(phoneDisplay, lang) },
                    onChangePhone = onChangePhone
                )
            }

            "waiting" -> {
                val waiting = verifyState as? TelegramVerifyState.Waiting ?: return@AnimatedContent
                WaitingVerificationView(
                    copy = copy,
                    state = waiting,
                    onOpenTelegram = { TelegramBotVerifier.openTelegramBot(context) },
                    onChangePhone = {
                        TelegramBotVerifier.cancelSession()
                        onChangePhone()
                    }
                )
            }

            else -> {
                val starting = verifyState as? TelegramVerifyState.Starting
                StartingBotView(
                    copy = copy,
                    phoneDisplay = phoneDisplay,
                    remainingSeconds = starting?.remainingSeconds ?: TelegramBotVerifier.SESSION_DURATION_SECONDS,
                    onChangePhone = {
                        TelegramBotVerifier.cancelSession()
                        onChangePhone()
                    }
                )
            }
        }
    }
}

@Composable
private fun StartingBotView(
    copy: TelegramCopy,
    phoneDisplay: String,
    remainingSeconds: Int,
    onChangePhone: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TelegramLogoCircle(size = 82.dp)
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = copy.title,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = EdaInk,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = phoneDisplay,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TelegramBlueDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = TelegramSoftBg,
            border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    color = TelegramBlue,
                    strokeWidth = 2.6.dp,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${copy.startingBot} (${formatCountdown(remainingSeconds)})",
                    color = EdaInk,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        ChangePhonePill(label = copy.changePhone, onClick = onChangePhone)
    }
}

@Composable
private fun WaitingVerificationView(
    copy: TelegramCopy,
    state: TelegramVerifyState.Waiting,
    onOpenTelegram: () -> Unit,
    onChangePhone: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "tg_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    val progress = (state.remainingSeconds.toFloat() / TelegramBotVerifier.SESSION_DURATION_SECONDS.toFloat())
        .coerceIn(0f, 1f)
    val timerColor = when {
        state.remainingSeconds <= 45 -> EdaRed
        state.remainingSeconds <= 120 -> Color(0xFFD97706)
        else -> EdaGreen
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Active Bot + 5-minute countdown badge
        Surface(
            shape = RoundedCornerShape(50),
            color = if (state.remainingSeconds <= 45) Color(0xFFFDECEC) else Color(0xFFEAF9F0),
            border = BorderStroke(1.dp, timerColor.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .alpha(if (state.botRunning) dotAlpha else 0.5f)
                        .clip(CircleShape)
                        .background(if (state.botRunning) timerColor else Color.Gray)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.botRunning) copy.botActiveLabel else copy.botPausedLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = timerColor
                )
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = timerColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = formatCountdown(state.remainingSeconds),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = timerColor
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Animated Telegram logo with radial countdown ring
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(112.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                drawCircle(
                    color = TelegramBlue.copy(alpha = 0.14f),
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = if (state.remainingSeconds <= 45) EdaRed else TelegramBlue,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            TelegramLogoCircle(
                size = 82.dp,
                modifier = Modifier.scale(if (state.openedTelegram) pulseScale else 1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (state.openedTelegram) copy.waitingTitle else copy.title,
            fontSize = 26.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.ExtraBold,
            color = EdaInk,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = state.expectedPhoneDisplay,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TelegramBlueDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when {
                state.botStartedInTelegram -> copy.botStartedHint
                state.openedTelegram -> copy.waitingSubtitle
                else -> copy.initialSubtitle
            },
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Color(0xFF4A4A55),
            textAlign = TextAlign.Center
        )

        // Waiting status card when user returned before verifying
        if (state.openedTelegram) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (state.botStartedInTelegram) Color(0xFFEAF9F0) else Color(0xFFFFF8E1),
                border = BorderStroke(
                    1.dp,
                    if (state.botStartedInTelegram) EdaGreen.copy(alpha = 0.35f) else EdaYellow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = if (state.botStartedInTelegram) EdaGreen else Color(0xFFB45309),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (state.botStartedInTelegram) copy.startedBadge else copy.waitingBadge,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EdaInk,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Wrong phone mismatch alert
        if (!state.phoneMismatchWarning.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFDECEC),
                border = BorderStroke(1.dp, EdaRed.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = EdaRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = state.phoneMismatchWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF7F1D1D),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else if (!state.statusNote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = state.statusNote,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF6B6B76),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Primary Telegram Action Button
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = TelegramBlue,
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenTelegram)
                .testTag("telegram_open_bot_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(listOf(TelegramBlue, TelegramBlueDark))
                    )
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                TelegramPlaneIcon(tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (state.openedTelegram) copy.reopenBotButton else copy.openBotButton,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Compact 3-step visual guide
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFF6F7FA),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelegramStepRow("1", copy.step1)
                TelegramStepRow("2", copy.step2)
                TelegramStepRow("3", copy.step3)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "@${state.botUsername} • ${copy.fiveMinuteNote}",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF7B7B86),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))
        ChangePhonePill(label = copy.changePhone, onClick = onChangePhone)
    }
}

@Composable
private fun TelegramStepRow(number: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(TelegramSoftBg)
        ) {
            Text(
                text = number,
                color = TelegramBlueDark,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = EdaInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun VerifiedSuccessView(
    copy: TelegramCopy,
    phoneDisplay: String,
    telegramName: String?
) {
    val popScale = remember { Animatable(0.3f) }
    val checkProgress = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.7f) }
    val ringAlpha = remember { Animatable(0.7f) }

    LaunchedEffect(Unit) {
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 260f)
        )
        checkProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(Unit) {
        ringScale.animateTo(1.55f, tween(900, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        ringAlpha.animateTo(0f, tween(900, easing = LinearEasing))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .scale(ringScale.value)
                    .alpha(ringAlpha.value)
                    .clip(CircleShape)
                    .background(EdaGreen)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(96.dp)
                    .scale(popScale.value)
                    .clip(CircleShape)
                    .background(EdaGreen)
            ) {
                Canvas(modifier = Modifier.size(46.dp)) {
                    val p = checkProgress.value
                    if (p > 0f) {
                        val start = Offset(size.width * 0.16f, size.height * 0.52f)
                        val mid = Offset(size.width * 0.42f, size.height * 0.78f)
                        val end = Offset(size.width * 0.86f, size.height * 0.24f)

                        val path = Path().apply {
                            moveTo(start.x, start.y)
                            val firstLeg = (p / 0.42f).coerceIn(0f, 1f)
                            lineTo(
                                start.x + (mid.x - start.x) * firstLeg,
                                start.y + (mid.y - start.y) * firstLeg
                            )
                            if (p > 0.42f) {
                                val secondLeg = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                                lineTo(
                                    mid.x + (end.x - mid.x) * secondLeg,
                                    mid.y + (end.y - mid.y) * secondLeg
                                )
                            }
                        }
                        drawPath(
                            path = path,
                            color = Color.White,
                            style = Stroke(
                                width = 6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = copy.verifiedTitle,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = EdaGreen,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (!telegramName.isNullOrBlank()) "$telegramName • $phoneDisplay" else phoneDisplay,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = EdaInk,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = copy.verifiedSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF5B5B66),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        CircularProgressIndicator(
            color = EdaGreen,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun ExpiredNoticeView(
    copy: TelegramCopy,
    message: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(Color(0xFFFDECEC))
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = EdaRed,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = copy.expiredTitle,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = EdaInk,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF5B5B66),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        ChangePhonePill(label = copy.backToPhone, onClick = onBack)
    }
}

@Composable
private fun ErrorNoticeView(
    copy: TelegramCopy,
    message: String,
    onRetry: () -> Unit,
    onChangePhone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(Color(0xFFFDECEC))
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = EdaRed,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = EdaInk,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TelegramBlue,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onRetry)
                .testTag("telegram_retry_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(copy.retryLabel, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        ChangePhonePill(label = copy.changePhone, onClick = onChangePhone)
    }
}

@Composable
private fun ChangePhonePill(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF3F3F6),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("telegram_change_phone_button")
    ) {
        Text(
            text = label,
            color = Color(0xFF3E3E48),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
        )
    }
}

@Composable
fun TelegramLogoCircle(
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF37AEE2), Color(0xFF1E96C8))
                )
            )
    ) {
        TelegramPlaneIcon(
            tint = Color.White,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun TelegramPlaneIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val plane = Path().apply {
            moveTo(w * 0.94f, h * 0.14f)
            lineTo(w * 0.06f, h * 0.48f)
            lineTo(w * 0.36f, h * 0.60f)
            lineTo(w * 0.78f, h * 0.30f)
            lineTo(w * 0.47f, h * 0.65f)
            lineTo(w * 0.78f, h * 0.88f)
            close()
        }
        drawPath(path = plane, color = tint)

        val fold = Path().apply {
            moveTo(w * 0.36f, h * 0.60f)
            lineTo(w * 0.41f, h * 0.87f)
            lineTo(w * 0.55f, h * 0.72f)
            lineTo(w * 0.47f, h * 0.65f)
            close()
        }
        drawPath(path = fold, color = tint.copy(alpha = 0.72f))
    }
}

private fun formatCountdown(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val mins = s / 60
    val secs = s % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private data class TelegramCopy(
    val title: String,
    val initialSubtitle: String,
    val waitingTitle: String,
    val waitingSubtitle: String,
    val botStartedHint: String,
    val waitingBadge: String,
    val startedBadge: String,
    val openBotButton: String,
    val reopenBotButton: String,
    val startingBot: String,
    val botActiveLabel: String,
    val botPausedLabel: String,
    val step1: String,
    val step2: String,
    val step3: String,
    val fiveMinuteNote: String,
    val changePhone: String,
    val verifiedTitle: String,
    val verifiedSubtitle: String,
    val expiredTitle: String,
    val backToPhone: String,
    val retryLabel: String
) {
    companion object {
        fun forLanguage(lang: AppLanguage): TelegramCopy = when (lang) {
            AppLanguage.UZ -> TelegramCopy(
                title = "Raqamni tasdiqlash",
                initialSubtitle = "Quyidagi Telegram tugmasini bosing. Botga o'tib Start va telefon raqamingizni yuborsangiz, ilova avtomatik ochiladi.",
                waitingTitle = "Tasdiqlash kutilmoqda",
                waitingSubtitle = "Telegram botga o'tib Start tugmasini bosing va pastdagi menyudan telefon raqamingizni yuboring.",
                botStartedHint = "Botda Start bosildi! Endi Telegramda pastdagi tugmadan raqamingizni yuboring.",
                waitingBadge = "Tasdiqlash kutilmoqda... Telegramda jarayonni yakunlang.",
                startedBadge = "Start qabul qilindi — telefon raqam yuborilishi kutilmoqda.",
                openBotButton = "Telegram orqali tasdiqlash",
                reopenBotButton = "Telegram botni qayta ochish",
                startingBot = "Telegram bot ishga tushirilmoqda",
                botActiveLabel = "Bot faol",
                botPausedLabel = "Tekshirilmoqda",
                step1 = "Tugmani bosing — Telegram bot avtomatik ochiladi",
                step2 = "Botda «Start» tugmasini bosing",
                step3 = "Pastdagi tugma orqali telefon raqamingizni yuboring",
                fiveMinuteNote = "5 daqiqalik sessiya",
                changePhone = "Raqamni o'zgartirish",
                verifiedTitle = "Account tasdiqlandi!",
                verifiedSubtitle = "Ilovaga avtomatik kirilmoqda...",
                expiredTitle = "Vaqt tugadi",
                backToPhone = "Raqam kiritishga qaytish",
                retryLabel = "Qayta urinish"
            )

            AppLanguage.TG -> TelegramCopy(
                title = "Тасдиқи рақам",
                initialSubtitle = "Тугмаи Telegram-ро пахш кунед. Дар бот Start пахш карда рақаматонро фиристед — барнома худкор кушода мешавад.",
                waitingTitle = "Тасдиқ интизор аст",
                waitingSubtitle = "Ба Telegram-бот гузашта Start-ро пахш кунед ва аз тугмаи поён рақаматонро фиристед.",
                botStartedHint = "Start қабул шуд! Акнун дар Telegram рақами телефони худро фиристед.",
                waitingBadge = "Тасдиқ интизор аст... Амалро дар Telegram анҷом диҳед.",
                startedBadge = "Start пахш шуд — фиристодани рақам интизор аст.",
                openBotButton = "Тасдиқ тавассути Telegram",
                reopenBotButton = "Ботро дубора кушоед",
                startingBot = "Telegram-бот оғоз мешавад",
                botActiveLabel = "Бот фаъол",
                botPausedLabel = "Санҷиш",
                step1 = "Тугмаро пахш кунед — бот худкор кушода мешавад",
                step2 = "Дар бот тугмаи «Start»-ро пахш кунед",
                step3 = "Тавассути тугмаи поён рақаматонро фиристед",
                fiveMinuteNote = "Сессияи 5-дақиқаӣ",
                changePhone = "Тағйири рақам",
                verifiedTitle = "Ҳисоб тасдиқ шуд!",
                verifiedSubtitle = "Ба барнома худкор ворид мешавед...",
                expiredTitle = "Вақт ба охир расид",
                backToPhone = "Бозгашт ба рақам",
                retryLabel = "Кӯшиши дубора"
            )

            AppLanguage.RU -> TelegramCopy(
                title = "Подтверждение номера",
                initialSubtitle = "Нажмите кнопку Telegram ниже. Перейдите в бот, нажмите Start и отправьте свой номер — приложение откроется автоматически.",
                waitingTitle = "Ожидается подтверждение",
                waitingSubtitle = "Откройте Telegram-бот, нажмите Start и отправьте свой номер телефона кнопкой внизу.",
                botStartedHint = "Start нажат! Теперь отправьте свой номер телефона через кнопку в Telegram.",
                waitingBadge = "Ожидается подтверждение... Завершите шаг в Telegram.",
                startedBadge = "Start получен — ожидаем отправку номера.",
                openBotButton = "Подтвердить через Telegram",
                reopenBotButton = "Открыть бот снова",
                startingBot = "Запуск Telegram-бота",
                botActiveLabel = "Бот активен",
                botPausedLabel = "Проверка",
                step1 = "Нажмите кнопку — бот откроется автоматически",
                step2 = "Нажмите «Start» в открывшемся боте",
                step3 = "Отправьте номер телефона кнопкой внизу",
                fiveMinuteNote = "Сессия на 5 минут",
                changePhone = "Изменить номер",
                verifiedTitle = "Аккаунт подтверждён!",
                verifiedSubtitle = "Выполняется автоматический вход...",
                expiredTitle = "Время истекло",
                backToPhone = "Вернуться к вводу номера",
                retryLabel = "Повторить"
            )

            AppLanguage.EN -> TelegramCopy(
                title = "Verify your number",
                initialSubtitle = "Tap the Telegram button below. Press Start in the bot and share your phone number — the app will sign you in automatically.",
                waitingTitle = "Waiting for verification",
                waitingSubtitle = "Open the Telegram bot, tap Start, and share your phone number using the bottom button.",
                botStartedHint = "Start received! Now share your phone number using the button in Telegram.",
                waitingBadge = "Waiting for verification... Please complete it in Telegram.",
                startedBadge = "Start pressed — waiting for your phone number.",
                openBotButton = "Verify with Telegram",
                reopenBotButton = "Open Telegram bot again",
                startingBot = "Starting Telegram bot",
                botActiveLabel = "Bot active",
                botPausedLabel = "Checking",
                step1 = "Tap the button — the bot opens automatically",
                step2 = "Press \"Start\" inside the Telegram bot",
                step3 = "Share your phone number with the bottom button",
                fiveMinuteNote = "5-minute session",
                changePhone = "Change number",
                verifiedTitle = "Account verified!",
                verifiedSubtitle = "Signing you in automatically...",
                expiredTitle = "Time expired",
                backToPhone = "Back to phone input",
                retryLabel = "Try again"
            )
        }
    }
}
