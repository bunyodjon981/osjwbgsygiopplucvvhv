package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.firebase.GoogleAuthHelper
import com.example.location.LocationHelper
import com.example.ui.components.TelegramVerificationPanel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.PhoneCountry
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BorrasonIdAuthScreen(
    isLoading: Boolean,
    authError: String?,
    onBack: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onPhoneAuthSuccess: (phone: String) -> Unit,
    onEmailAuthSubmit: (email: String, displayName: String, isRegister: Boolean) -> Unit,
    onAdminAccessVerified: () -> Unit,
    shaFingerprints: GoogleAuthHelper.SigningFingerprints? = null,
    onDismissShaDialog: () -> Unit = {},
    onShowShaFingerprints: () -> Unit = {},
    adminPassword: String = "admin2009",
    isCloudSignedIn: Boolean = false,
    pendingVerifiedPhone: String = "",
    onQuickSwitchLanguage: (AppLanguage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var selectedCountry by remember(strings.language) { mutableStateOf(PhoneCountry.fromLanguage(strings.language)) }
    var showCountrySheet by remember { mutableStateOf(false) }
    var phoneDigits by remember { mutableStateOf("") }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var phoneOtpStep by remember { mutableStateOf(false) }

    BackHandler(onBack = {
        if (phoneOtpStep) {
            phoneOtpStep = false
        } else {
            onBack()
        }
    })

    var showMoreSheet by remember { mutableStateOf(false) }
    var showEmailSheet by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var emailStep by remember { mutableIntStateOf(0) } // 0=email, 1=password (+ name if register)
    var isRegisterMode by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header matching Screenshot 3: Back arrow + Centered "Боррасон ID"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 28.dp)
        ) {
            IconButton(
                onClick = {
                    if (phoneOtpStep) {
                        phoneOtpStep = false
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("auth_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Orqaga",
                    tint = Color(0xFF1F1F24)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = "Боррасон",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1F1F24)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = Color(0xFF1F1F24)
                ) {
                    Text(
                        text = "ID",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = phoneOtpStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "phone_auth_step"
        ) { isOtp ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isOtp) {
                    Text(
                        text = strings.enterPhoneTitle,
                        fontSize = 28.sp,
                        lineHeight = 33.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F1F24),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.enterPhoneSubtitle,
                        fontSize = 16.sp,
                        color = Color(0xFF4A4A55),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    // Outlined Pill Phone Input matching Screenshot 3
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .border(
                                1.8.dp,
                                if (phoneError != null) EdaRed else Color(0xFF1F1F24),
                                RoundedCornerShape(30.dp)
                            ),
                        shape = RoundedCornerShape(30.dp),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xFFF3F3F6),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { showCountrySheet = true }
                                    .testTag("auth_country_picker")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(selectedCountry.flagEmoji, fontSize = 18.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = selectedCountry.dialCode,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1F1F24)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (phoneDigits.isEmpty()) {
                                    Text(
                                        text = selectedCountry.placeholder,
                                        fontSize = 18.sp,
                                        color = Color(0xFF8C8C96)
                                    )
                                }
                                BasicTextField(
                                    value = phoneDigits,
                                    onValueChange = { raw ->
                                        phoneDigits = selectedCountry.extractLocalDigits(raw)
                                        phoneError = null
                                    },
                                    singleLine = true,
                                    visualTransformation = selectedCountry.visualTransformation(),
                                    textStyle = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF1F1F24)
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    cursorBrush = SolidColor(Color(0xFF1F1F24)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_phone_input")
                                )
                            }
                            if (phoneDigits.isNotEmpty()) {
                                IconButton(onClick = {
                                    phoneDigits = ""
                                    phoneError = null
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Tozalash",
                                        tint = Color(0xFF1F1F24),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (phoneError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = phoneError!!,
                            color = EdaRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (pendingVerifiedPhone.isNotBlank() && !isCloudSignedIn) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFE6F7EC),
                            border = BorderStroke(1.dp, EdaGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EdaGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Raqam tasdiqlandi ($pendingVerifiedPhone). Hisobni saqlash uchun Google tugmasini bosing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EdaInk
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Google "G" Icon Button — real cloud Sign-In
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isLoading) { onGoogleSignIn() }
                                .testTag("google_sign_in_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                GoogleGLogo(modifier = Modifier.size(30.dp))
                            }
                        }
                    }

                    if (!authError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = authError,
                            color = EdaRed,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EdaYellow,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onShowShaFingerprints)
                                .testTag("show_sha_keys_chip")
                        ) {
                            Text(
                                text = "SHA-1 / SHA-256 va linkni ko'rish",
                                color = EdaInk,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Primary Charcoal "Kirish" button — ONLY Phone OTP login!
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF212026),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = !isLoading) {
                                if (phoneDigits.length == selectedCountry.maxDigits) {
                                    phoneError = null
                                    phoneOtpStep = true
                                } else {
                                    phoneError = "${strings.phoneErrorFull} (${selectedCountry.dialCode}, ${selectedCountry.maxDigits} raqam)"
                                }
                            }
                            .testTag("auth_login_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Text(
                                    text = strings.signIn,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Outlined White "Yana" button matching Screenshot 3
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFDADAE0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showMoreSheet = true }
                            .testTag("auth_more_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.moreOptions,
                                color = Color(0xFF1F1F24),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = strings.authFooterNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF7B7B86),
                        textAlign = TextAlign.Center
                    )
                } else {
                    TelegramVerificationPanel(
                        phoneDisplay = selectedCountry.formatFull(phoneDigits),
                        onVerified = { verifiedPhone ->
                            onPhoneAuthSuccess(verifiedPhone)
                            if (!isCloudSignedIn) {
                                phoneOtpStep = false
                            }
                        },
                        onChangePhone = {
                            phoneOtpStep = false
                        },
                        onExpiredReturn = {
                            phoneOtpStep = false
                            phoneError = "5 daqiqalik muddat tugadi. Qayta urinib ko'ring."
                        }
                    )
                }
            }
        }
    }

    // "Yana" Bottom Sheet containing "Email orqali"
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = strings.otherSignInMethods,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F1F24)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF5F5F7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            showMoreSheet = false
                            emailStep = 0
                            emailInput = ""
                            nameInput = ""
                            passwordInput = ""
                            isRegisterMode = false
                            emailError = null
                            showEmailSheet = true
                        }
                        .testTag("auth_email_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EdaYellow)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = EdaInk)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.viaEmail,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1F1F24)
                            )
                            Text(
                                text = strings.viaEmailSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF6B6B76)
                            )
                        }
                    }
                }
            }
        }
    }

    // Standard Email Sign-In / Registration Sheet
    if (showEmailSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEmailSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(EdaYellow)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = EdaInk
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isRegisterMode) strings.register else strings.emailSignInTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = EdaInk
                        )
                        Text(
                            text = when (emailStep) {
                                0 -> strings.enterEmailTitle
                                else -> if (isRegisterMode) strings.enterDetailsSubtitle else strings.enterPasswordSubtitle
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6B6B76)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                when (emailStep) {
                    0 -> {
                        val goNextFromEmail = {
                            val trimmed = emailInput.trim()
                            if (trimmed.contains("@") && trimmed.contains(".") && trimmed.length >= 5) {
                                if (trimmed.equals("admin@admin.com", ignoreCase = true)) {
                                    isRegisterMode = false
                                }
                                emailStep = 1
                                emailError = null
                            } else {
                                emailError = strings.emailErrorInvalid
                            }
                        }
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = {
                                emailInput = it
                                emailError = null
                            },
                            label = { Text("Email") },
                            placeholder = { Text("ism@example.com") },
                            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(onNext = { goNextFromEmail() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EdaInk,
                                focusedLabelColor = EdaInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("email_auth_input")
                        )
                        if (emailError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(emailError!!, color = EdaRed, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = EdaYellow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { goNextFromEmail() }
                                .testTag("email_auth_next_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(strings.next, color = EdaInk, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                        }
                    }

                    else -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF5F5F7),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = emailInput.trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = EdaInk
                                )
                                Text(
                                    text = strings.change,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2B6EF3),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            emailStep = 0
                                            emailError = null
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val isAdminEmail = emailInput.trim().equals("admin@admin.com", ignoreCase = true)
                        if (isAdminEmail) {
                            val submitAdminForm = {
                                val passClean = passwordInput.trim()
                                val expectedAdminPass = adminPassword.trim().ifBlank { "admin2009" }
                                if (passClean == expectedAdminPass) {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    emailError = null
                                    showEmailSheet = false
                                    onAdminAccessVerified()
                                } else {
                                    emailError = "Parol noto'g'ri"
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = {
                                    passwordInput = it
                                    emailError = null
                                },
                                label = { Text(strings.password) },
                                placeholder = { Text(strings.passwordHint) },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (passwordVisible) "Parolni yashirish" else "Parolni ko'rsatish"
                                        )
                                    }
                                },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitAdminForm() }),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EdaInk,
                                    focusedLabelColor = EdaInk
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("email_auth_password_input")
                            )
                            if (emailError != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(emailError!!, color = EdaRed, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = EdaInk,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { submitAdminForm() }
                                    .testTag("email_auth_submit_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = strings.signIn,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFFF8E1),
                                border = BorderStroke(1.dp, Color(0xFFFFB300)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Hisobingiz barcha qurilmalarda saqlanishi va foydalanuvchilar ro'yxatida ko'rinishi uchun Google hisobingiz bilan kiring.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EdaInk,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = EdaYellow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isLoading) {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        showEmailSheet = false
                                        onGoogleSignIn()
                                    }
                                    .testTag("email_sheet_google_signin_btn")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GoogleGLogo(modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Google orqali kirish",
                                        color = EdaInk,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCountrySheet) {
        PhoneCountryPickerSheet(
            selected = selectedCountry,
            onDismiss = { showCountrySheet = false },
            onSelect = { country ->
                selectedCountry = country
                phoneDigits = phoneDigits.take(country.maxDigits)
                phoneError = null
                showCountrySheet = false
                onQuickSwitchLanguage(country.language)
            }
        )
    }

}

@Composable
internal fun ShaFingerprintsDialog(
    shaFingerprints: GoogleAuthHelper.SigningFingerprints,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    val projectId = remember {
        runCatching { FirebaseApp.getInstance().options.projectId }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "gen-lang-client-0720714416"
    }
    val firebaseConsoleUrl = remember(projectId) {
        "https://console.firebase.google.com/project/$projectId/settings/general"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = "SHA kalitlarini yangilang",
                fontWeight = FontWeight.ExtraBold,
                color = EdaInk
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "APK yangi kalit bilan imzolangan bo'lsa, Google orqali kirish ishlashi uchun quyidagi SHA-1 va SHA-256 kalitlarni nusxalab, pastdagi havola orqali yangilang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4A4A55)
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EdaYellow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val opened = runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(firebaseConsoleUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                ctx.startActivity(intent)
                            }.isSuccess
                            if (!opened) {
                                copyTextToClipboard(ctx, "Yangilash havolasi", firebaseConsoleUrl)
                                copiedLabel = "link"
                            }
                        }
                        .testTag("open_firebase_sha_link_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Havolani ochish",
                            tint = EdaInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Yangilash sahifasini ochish",
                            color = EdaInk,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                FingerprintCopyRow(
                    label = "Yangilash havolasi (Link)",
                    value = firebaseConsoleUrl,
                    copied = copiedLabel == "link",
                    onCopy = {
                        copyTextToClipboard(ctx, "Yangilash havolasi", firebaseConsoleUrl)
                        copiedLabel = "link"
                    }
                )
                FingerprintCopyRow(
                    label = "Package name",
                    value = shaFingerprints.packageName,
                    copied = copiedLabel == "pkg",
                    onCopy = {
                        copyTextToClipboard(ctx, "Package name", shaFingerprints.packageName)
                        copiedLabel = "pkg"
                    }
                )
                FingerprintCopyRow(
                    label = "SHA-1",
                    value = shaFingerprints.sha1,
                    copied = copiedLabel == "sha1",
                    onCopy = {
                        copyTextToClipboard(ctx, "SHA-1", shaFingerprints.sha1)
                        copiedLabel = "sha1"
                    }
                )
                FingerprintCopyRow(
                    label = "SHA-256",
                    value = shaFingerprints.sha256,
                    copied = copiedLabel == "sha256",
                    onCopy = {
                        copyTextToClipboard(ctx, "SHA-256", shaFingerprints.sha256)
                        copiedLabel = "sha256"
                    }
                )
            }
        },
        confirmButton = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EdaInk,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onDismiss)
            ) {
                Text(
                    text = "Tushunarli",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    )
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
    cm?.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
}

@Composable
private fun FingerprintCopyRow(
    label: String,
    value: String,
    copied: Boolean,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF5F5F7),
        border = BorderStroke(1.dp, if (copied) EdaGreen else Color(0xFFE3E3EA)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, fontWeight = FontWeight.Bold, color = EdaInk, style = MaterialTheme.typography.labelLarge)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (copied) EdaGreen else EdaYellow,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCopy)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Nusxalash",
                            tint = if (copied) Color.White else EdaInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (copied) "Nusxalandi" else "Nusxa",
                            color = if (copied) Color.White else EdaInk,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                color = Color(0xFF2B2B33),
                style = MaterialTheme.typography.labelSmall,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun OnboardingFlowScreen(
    displayName: String,
    initialPhone: String,
    onComplete: (phone: String, addressLabel: String, addressStreet: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableIntStateOf(0) } // 0=location, 1=phone, 2=otp
    var addressLabel by remember { mutableStateOf("") }
    var addressStreet by remember { mutableStateOf("") }
    var locationStatus by remember { mutableStateOf<String?>(null) }
    var detectingLocation by remember { mutableStateOf(false) }
    var waitingForGpsSettings by remember { mutableStateOf(false) }

    val initialCountry = remember(strings.language) { PhoneCountry.fromLanguage(strings.language) }
    var selectedCountry by remember(strings.language) { mutableStateOf(initialCountry) }
    var showCountrySheet by remember { mutableStateOf(false) }
    var phoneDigits by remember {
        val raw = initialPhone.filter { it.isDigit() }
        val stripped = raw
            .removePrefix("998")
            .removePrefix("992")
            .removePrefix("7")
            .removePrefix("1")
        mutableStateOf(stripped.take(initialCountry.maxDigits))
    }
    var onboardingPhoneError by remember { mutableStateOf<String?>(null) }

    fun detectRealLocationNow() {
        if (detectingLocation) return
        if (!LocationHelper.isLocationEnabled(context)) {
            locationStatus = strings.locDialogBodyGpsOff
            waitingForGpsSettings = true
            LocationHelper.openLocationSettings(context)
            return
        }
        detectingLocation = true
        locationStatus = strings.locDialogDetecting
        scope.launch {
            val detected = LocationHelper.fetchCurrentAddress(context, strings.language.locale)
            detectingLocation = false
            if (detected != null) {
                addressLabel = detected.first
                addressStreet = detected.second
                locationStatus = "${strings.locDialogDetectedPrefix} ${detected.first}"
            } else {
                locationStatus = strings.locDialogFailed
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            detectRealLocationNow()
        } else {
            locationStatus = strings.locDialogFailed
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForGpsSettings) {
                if (LocationHelper.hasLocationPermission(context) && LocationHelper.isLocationEnabled(context)) {
                    waitingForGpsSettings = false
                    detectRealLocationNow()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Progress dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    if (step > 0) step-- else onBack()
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Orqaga", tint = EdaInk)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .width(if (idx == step) 28.dp else 10.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(if (idx <= step) EdaYellow else Color(0xFFE5E5EA))
                    )
                }
            }
            Spacer(modifier = Modifier.width(48.dp))
        }

        Spacer(modifier = Modifier.height(18.dp))

        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding_step"
        ) { currentStep ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when (currentStep) {
                    0 -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(EdaYellow)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = EdaInk, modifier = Modifier.size(34.dp))
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "${strings.helloUser}, $displayName!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = EdaInk
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.onboardingLocSubtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFF5B5B66)
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF5F5F7),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (LocationHelper.hasLocationPermission(context)) {
                                        detectRealLocationNow()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                                .testTag("request_location_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (detectingLocation) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = EdaInk)
                                } else {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = EdaGreen)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(strings.autoDetectLocation, fontWeight = FontWeight.Bold, color = EdaInk)
                                    Text(
                                        text = locationStatus ?: strings.gpsDetectHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (addressStreet.isNotBlank()) EdaGreen else Color(0xFF6B6B76)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = addressStreet,
                            onValueChange = { addressStreet = it },
                            label = { Text(strings.streetAndHouse) },
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(28.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = EdaYellow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { step = 1 }
                                .testTag("onboarding_location_next")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(strings.continueText, color = EdaInk, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                            }
                        }
                    }

                    1 -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(EdaYellow)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, tint = EdaInk, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = strings.enterPhoneOnboardingTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = EdaInk
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.enterPhoneOnboardingSubtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFF5B5B66)
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .border(1.8.dp, EdaInk, RoundedCornerShape(30.dp)),
                            shape = RoundedCornerShape(30.dp),
                            color = Color.White
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = Color(0xFFF3F3F6),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { showCountrySheet = true }
                                        .testTag("onboarding_country_picker")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(selectedCountry.flagEmoji, fontSize = 18.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(selectedCountry.dialCode, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EdaInk)
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (phoneDigits.isEmpty()) {
                                        Text(
                                            text = selectedCountry.placeholder,
                                            fontSize = 18.sp,
                                            color = Color(0xFF8C8C96)
                                        )
                                    }
                                    BasicTextField(
                                        value = phoneDigits,
                                        onValueChange = { raw ->
                                            phoneDigits = selectedCountry.extractLocalDigits(raw)
                                            onboardingPhoneError = null
                                        },
                                        singleLine = true,
                                        visualTransformation = selectedCountry.visualTransformation(),
                                        textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, color = EdaInk),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        cursorBrush = SolidColor(EdaInk),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_phone_input")
                                    )
                                }
                            }
                        }

                        if (onboardingPhoneError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = onboardingPhoneError!!,
                                color = EdaRed,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(28.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = EdaInk,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    if (phoneDigits.length == selectedCountry.maxDigits) {
                                        onboardingPhoneError = null
                                        step = 2
                                    } else {
                                        onboardingPhoneError = "${strings.phoneErrorFull} (${selectedCountry.dialCode}, ${selectedCountry.maxDigits} raqam)"
                                    }
                                }
                                .testTag("onboarding_send_code_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(strings.next, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            }
                        }
                    }

                    else -> {
                        TelegramVerificationPanel(
                            phoneDisplay = selectedCountry.formatFull(phoneDigits),
                            onVerified = { verifiedPhone ->
                                onComplete(verifiedPhone, addressLabel, addressStreet)
                            },
                            onChangePhone = {
                                step = 1
                            },
                            onExpiredReturn = {
                                step = 1
                                onboardingPhoneError = "5 daqiqalik muddat tugadi. Qayta urinib ko'ring."
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCountrySheet) {
        PhoneCountryPickerSheet(
            selected = selectedCountry,
            onDismiss = { showCountrySheet = false },
            onSelect = { country ->
                selectedCountry = country
                phoneDigits = phoneDigits.take(country.maxDigits)
                showCountrySheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhoneCountryPickerSheet(
    selected: PhoneCountry,
    onDismiss: () -> Unit,
    onSelect: (PhoneCountry) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Davlat / Country",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = EdaInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            PhoneCountry.entries.forEach { country ->
                val isSelected = country == selected
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) Color(0xFFFFF8D6) else Color(0xFFF5F5F7),
                    border = if (isSelected) BorderStroke(1.5.dp, EdaYellow) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(country) }
                        .testTag("country_option_${country.isoCode.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(country.flagEmoji, fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(country.displayName, fontWeight = FontWeight.Bold, color = EdaInk, fontSize = 16.sp)
                                Text(country.dialCode, style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B6B76))
                            }
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EdaGreen)
                        }
                    }
                }
            }
        }
    }
}

private fun formatUzPhoneDigits(digits: String): String {
    if (digits.isEmpty()) return ""
    val sb = StringBuilder()
    for (i in digits.indices) {
        when (i) {
            0 -> sb.append('(')
            2 -> sb.append(") ")
            5, 7 -> sb.append('-')
        }
        sb.append(digits[i])
    }
    return sb.toString()
}

@Composable
fun UzbekistanFlagCircle(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(CircleShape)) {
        val w = size.width
        val h = size.height
        // Blue stripe
        drawRect(color = Color(0xFF1EB53A), topLeft = Offset(0f, h * 0.67f), size = Size(w, h * 0.33f))
        // White stripe
        drawRect(color = Color.White, topLeft = Offset(0f, h * 0.33f), size = Size(w, h * 0.34f))
        // Top Blue
        drawRect(color = Color(0xFF0099B5), topLeft = Offset(0f, 0f), size = Size(w, h * 0.33f))
        // Red thin dividers
        drawRect(color = Color(0xFFCE1126), topLeft = Offset(0f, h * 0.32f), size = Size(w, h * 0.04f))
        drawRect(color = Color(0xFFCE1126), topLeft = Offset(0f, h * 0.64f), size = Size(w, h * 0.04f))
        // Crescent & tiny dots
        drawCircle(color = Color.White, radius = h * 0.09f, center = Offset(w * 0.25f, h * 0.16f))
        drawCircle(color = Color(0xFF0099B5), radius = h * 0.075f, center = Offset(w * 0.28f, h * 0.16f))
    }
}

@Composable
fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.width * 0.19f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        // Red top
        drawArc(Color(0xFFEA4335), startAngle = -140f, sweepAngle = 95f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        // Yellow left
        drawArc(Color(0xFFFBBC05), startAngle = 140f, sweepAngle = 85f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        // Green bottom
        drawArc(Color(0xFF34A853), startAngle = 45f, sweepAngle = 100f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        // Blue right
        drawArc(Color(0xFF4285F4), startAngle = -10f, sweepAngle = 60f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        // Horizontal bar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width * 0.92f, size.height * 0.50f),
            strokeWidth = stroke
        )
    }
}
