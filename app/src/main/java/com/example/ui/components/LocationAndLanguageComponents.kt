package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.location.LocationHelper
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow
import kotlinx.coroutines.launch

/**
 * Full-screen animated spinning transition shown when switching app language.
 * Spins dual orbital rings + rotating globe/flag emblem while updating strings and routing home.
 */
@Composable
fun LanguageTransitionOverlay(
    targetLanguage: AppLanguage,
    modifier: Modifier = Modifier
) {
    val targetStrings = remember(targetLanguage) { AppStrings.forLanguage(targetLanguage) }
    val infinite = rememberInfiniteTransition(label = "lang_spin")

    val outerRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rot"
    )
    val innerRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rot"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lang_pulse"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(EdaInk.copy(alpha = 0.94f))
            .clickable(enabled = false, onClick = {})
            .testTag("language_transition_overlay")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(136.dp)
            ) {
                // Outer spinning yellow arc
                Canvas(
                    modifier = Modifier
                        .size(136.dp)
                        .graphicsLayer { rotationZ = outerRotation }
                ) {
                    drawArc(
                        color = EdaYellow,
                        startAngle = 0f,
                        sweepAngle = 220f,
                        useCenter = false,
                        style = Stroke(width = 10f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = EdaYellow.copy(alpha = 0.25f),
                        startAngle = 240f,
                        sweepAngle = 100f,
                        useCenter = false,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }

                // Inner counter-spinning white ring
                Canvas(
                    modifier = Modifier
                        .size(102.dp)
                        .graphicsLayer { rotationZ = innerRotation }
                ) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.85f),
                        startAngle = 45f,
                        sweepAngle = 170f,
                        useCenter = false,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }

                // Pulsing center badge with target flag & language code
                Surface(
                    shape = CircleShape,
                    color = EdaYellow,
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                            rotationY = outerRotation * 0.5f
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = targetLanguage.flagEmoji,
                            fontSize = 34.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = targetLanguage.nativeName,
                color = EdaYellow,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = targetStrings.changingLanguageTitle,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = targetStrings.changingLanguageSubtitle,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * First-launch automatic GPS location dialog.
 * - Requests runtime location permission automatically.
 * - If device Location Services (GPS) are OFF, prompts user to enable them via system settings.
 * - Automatically retries & resolves real address on ON_RESUME when returning from Settings!
 */
@Composable
fun LocationPromptDialog(
    onAddressDetected: (label: String, street: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember { mutableStateOf(LocationHelper.hasLocationPermission(context)) }
    var isGpsEnabled by remember { mutableStateOf(LocationHelper.isLocationEnabled(context)) }
    var isDetecting by remember { mutableStateOf(false) }
    var waitingForSettingsReturn by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var detectedPair by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun runDetection() {
        if (isDetecting) return
        val permNow = LocationHelper.hasLocationPermission(context)
        val gpsNow = LocationHelper.isLocationEnabled(context)
        hasPermission = permNow
        isGpsEnabled = gpsNow
        if (!permNow || !gpsNow) return

        isDetecting = true
        statusMessage = strings.locDialogDetecting
        scope.launch {
            val result = LocationHelper.fetchCurrentAddress(context, strings.language.locale)
            isDetecting = false
            if (result != null) {
                detectedPair = result
                statusMessage = "${strings.locDialogDetectedPrefix} ${result.first}"
                onAddressDetected(result.first, result.second)
            } else {
                statusMessage = strings.locDialogFailed
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasPermission = granted
        isGpsEnabled = LocationHelper.isLocationEnabled(context)
        if (granted && isGpsEnabled) {
            runDetection()
        }
    }

    // Auto-check when dialog opens
    LaunchedEffect(Unit) {
        hasPermission = LocationHelper.hasLocationPermission(context)
        isGpsEnabled = LocationHelper.isLocationEnabled(context)
        if (hasPermission && isGpsEnabled) {
            runDetection()
        } else if (!hasPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Re-check automatically when returning from Android Location Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val permNow = LocationHelper.hasLocationPermission(context)
                val gpsNow = LocationHelper.isLocationEnabled(context)
                hasPermission = permNow
                isGpsEnabled = gpsNow
                if (waitingForSettingsReturn && permNow && gpsNow) {
                    waitingForSettingsReturn = false
                    runDetection()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("first_launch_location_dialog")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !isGpsEnabled && hasPermission -> Color(0xFFFFEBEE)
                                detectedPair != null -> Color(0xFFE6F7EC)
                                else -> EdaYellow
                            }
                        )
                ) {
                    when {
                        isDetecting -> CircularProgressIndicator(
                            color = EdaInk,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        !isGpsEnabled && hasPermission -> Icon(
                            imageVector = Icons.Rounded.LocationOff,
                            contentDescription = null,
                            tint = EdaRed,
                            modifier = Modifier.size(36.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = if (detectedPair != null) EdaGreen else EdaInk,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = strings.locDialogTitle,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = when {
                        statusMessage != null -> statusMessage!!
                        hasPermission && !isGpsEnabled -> strings.locDialogBodyGpsOff
                        else -> strings.locDialogBodyPermission
                    },
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Primary Action Button
                val btnLabel: String
                val onPrimaryClick: () -> Unit
                val showSettingsIcon: Boolean
                when {
                    isDetecting -> {
                        btnLabel = strings.locDialogDetecting
                        onPrimaryClick = {}
                        showSettingsIcon = false
                    }
                    !hasPermission -> {
                        btnLabel = strings.locDialogAllowLocation
                        onPrimaryClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                        showSettingsIcon = false
                    }
                    !isGpsEnabled -> {
                        btnLabel = strings.locDialogTurnOnGps
                        onPrimaryClick = {
                            waitingForSettingsReturn = true
                            LocationHelper.openLocationSettings(context)
                        }
                        showSettingsIcon = true
                    }
                    else -> {
                        btnLabel = strings.locDialogRetry
                        onPrimaryClick = { runDetection() }
                        showSettingsIcon = false
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EdaYellow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isDetecting, onClick = onPrimaryClick)
                        .testTag("location_dialog_primary_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        if (showSettingsIcon) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = EdaInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = btnLabel,
                            color = EdaInk,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("location_dialog_skip_btn")
                ) {
                    Text(
                        text = strings.locDialogSkip,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Clean 4-language picker BottomSheet (UZ / TG / RU / EN).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerBottomSheet(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(EdaYellow)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = EdaInk
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = strings.chooseLanguage,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            AppLanguage.entries.forEach { lang ->
                val selected = lang == currentLanguage
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) EdaYellow.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectLanguage(lang) }
                        .testTag("lang_option_${lang.code}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = lang.flagEmoji, fontSize = 26.sp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = lang.nativeName,
                                    fontSize = 17.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = lang.code.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EdaInk,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
