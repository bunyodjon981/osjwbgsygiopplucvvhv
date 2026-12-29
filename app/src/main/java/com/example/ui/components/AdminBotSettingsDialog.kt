package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed

private val BotTelegramBlue = Color(0xFF26A5E4)

@Composable
fun AdminBotSettingsDialog(
    isConfigured: Boolean,
    botUsername: String,
    isSyncedFirebase: Boolean,
    isSaving: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onSaveToken: (String) -> Unit,
    onClearToken: () -> Unit,
    onClearMessages: () -> Unit,
    onDismiss: () -> Unit
) {
    var tokenInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {
            onClearMessages()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TelegramLogoCircle(size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Botni sozlash",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = EdaInk
                            )
                            Text(
                                text = "Telegram raqam tasdiqlash boti",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B6B76)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onClearMessages()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("admin_bot_dialog_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Yopish", tint = EdaInk)
                    }
                }

                // Live status card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isConfigured) Color(0xFFEAF9F0) else Color(0xFFFFF8E1),
                    border = BorderStroke(
                        1.dp,
                        if (isConfigured) EdaGreen.copy(alpha = 0.35f) else Color(0xFFF59E0B).copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isConfigured) EdaGreen else Color(0xFFD97706))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isConfigured) {
                                    if (botUsername.isNotBlank()) "Faol bot: @$botUsername" else "Bot ulangan"
                                } else {
                                    "Bot tokeni hali sozlanmagan"
                                },
                                fontWeight = FontWeight.Bold,
                                color = EdaInk,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = when {
                                    isConfigured && isSyncedFirebase ->
                                        "Firebase bilan ulangan • tashqi serversiz doimiy faol"
                                    isConfigured ->
                                        "Faol va tayyor • Firebase orqali avtomatik muvofiqlashtiriladi"
                                    else ->
                                        "Pastga @BotFather dan olingan tokenni kiriting"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4A4A55)
                            )
                        }
                    }
                }

                // Token input
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it
                        onClearMessages()
                    },
                    label = { Text("Telegram Bot Token") },
                    placeholder = { Text("123456789:ABCdef...") },
                    singleLine = true,
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showToken) "Tokenni yashirish" else "Tokenni ko'rsatish"
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BotTelegramBlue,
                        focusedLabelColor = BotTelegramBlue
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_bot_token_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFDECEC),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = EdaRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                color = Color(0xFF7F1D1D),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFEAF9F0),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EdaGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = statusMessage,
                                color = Color(0xFF14532D),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Save & verify button
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BotTelegramBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isSaving && tokenInput.isNotBlank()) {
                            onSaveToken(tokenInput)
                        }
                        .testTag("admin_bot_save_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSaving) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Tekshirilmoqda...",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = "Tekshirish va saqlash",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                if (isConfigured) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF5F5F7),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isSaving) {
                                tokenInput = ""
                                onClearToken()
                            }
                            .testTag("admin_bot_clear_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = EdaRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tokenni o'chirish",
                                color = EdaRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Security hint
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF6F7FA),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Security,
                            contentDescription = null,
                            tint = Color(0xFF4A4A55),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Xavfsizlik uchun bot tokenini faqat tasdiqlangan Admin o'qiy va yozishi mumkin.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF5B5B66),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
