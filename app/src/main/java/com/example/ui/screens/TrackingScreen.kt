package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStage
import com.example.ui.components.formatSum
import com.example.ui.theme.EdaAmber
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaGreenSoft
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaYellow
import com.example.ui.theme.MapBuilding
import com.example.ui.theme.MapBuildingDark
import com.example.ui.theme.MapLand
import com.example.ui.theme.MapLandDark
import com.example.ui.theme.MapPark
import com.example.ui.theme.MapParkDark
import com.example.ui.theme.MapRoadBorder
import com.example.ui.theme.MapRoadBorderDark
import com.example.ui.theme.MapRoadMajor
import com.example.ui.theme.MapRoadMajorDark
import com.example.ui.theme.MapWater
import com.example.ui.theme.MapWaterDark

@Composable
fun TrackingScreen(
    order: OrderRecord,
    darkTheme: Boolean,
    chatMessages: List<ChatMessage>,
    onBack: () -> Unit,
    onAdvanceStage: () -> Unit,
    onCallCourier: () -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showChatDialog by remember { mutableStateOf(false) }

    val targetProgress = when (order.stage) {
        OrderStage.CONFIRMED -> 0.08f
        OrderStage.PREPARING -> 0.25f
        OrderStage.COURIER_ON_WAY -> 0.62f
        OrderStage.ARRIVING -> 0.92f
        OrderStage.DELIVERED -> 1.0f
    }
    val courierProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "courier_pos"
    )

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 16f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_r"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_a"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed Yandex-style stylized city map Canvas
        LiveCityMapCanvas(
            courierProgress = courierProgress,
            pulseRadius = pulseRadius,
            pulseAlpha = pulseAlpha,
            darkTheme = darkTheme,
            modifier = Modifier.fillMaxSize()
        )

        // Top floating header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Orqaga",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp
            ) {
                Text(
                    text = "Buyurtma #${order.id.takeLast(5)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.width(48.dp))
        }

        // Bottom Live Tracking Sheet Card
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outline)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = order.stage.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = order.stage.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (order.stage == OrderStage.DELIVERED) EdaGreenSoft else EdaYellow
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            if (order.stage == OrderStage.DELIVERED) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EdaGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Text(
                                    text = "${order.stage.etaMinutes}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EdaInk
                                )
                                Text(
                                    text = "daq",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EdaInk
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4-stage segmented progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(4) { idx ->
                        val active = order.stage.stepIndex >= idx + 1 || order.stage == OrderStage.DELIVERED
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        order.stage == OrderStage.DELIVERED -> EdaGreen
                                        active -> EdaYellow
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Courier Info Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(EdaYellow)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeliveryDining,
                                    contentDescription = null,
                                    tint = EdaInk,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = order.courierName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = EdaAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${order.courierRating}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = order.courierTransport,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { showChatDialog = true }) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "Kuryerga yozish",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(onClick = onCallCourier) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Qo'ng'iroq qilish",
                                        tint = EdaGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Order summary line
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = order.vendorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatSum(order.totalAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = order.itemsSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )

                if (order.stage != OrderStage.DELIVERED) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onAdvanceStage)
                            .testTag("advance_stage_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Keyingi bosqichni ko'rish →",
                                style = MaterialTheme.typography.labelLarge,
                                color = EdaInk,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showChatDialog) {
        CourierChatDialog(
            courierName = order.courierName,
            messages = chatMessages,
            onDismiss = { showChatDialog = false },
            onSend = onSendMessage
        )
    }
}

@Composable
private fun LiveCityMapCanvas(
    courierProgress: Float,
    pulseRadius: Float,
    pulseAlpha: Float,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val landColor = if (darkTheme) MapLandDark else MapLand
    val parkColor = if (darkTheme) MapParkDark else MapPark
    val waterColor = if (darkTheme) MapWaterDark else MapWater
    val roadColor = if (darkTheme) MapRoadMajorDark else MapRoadMajor
    val roadBorderColor = if (darkTheme) MapRoadBorderDark else MapRoadBorder
    val buildingColor = if (darkTheme) MapBuildingDark else MapBuilding

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height * 0.62f

        // Background land
        drawRect(color = landColor)

        // Parks
        drawRoundRect(
            color = parkColor,
            topLeft = Offset(w * 0.06f, h * 0.14f),
            size = Size(w * 0.30f, h * 0.24f),
            cornerRadius = CornerRadius(32f, 32f)
        )
        drawRoundRect(
            color = parkColor,
            topLeft = Offset(w * 0.66f, h * 0.44f),
            size = Size(w * 0.28f, h * 0.28f),
            cornerRadius = CornerRadius(36f, 36f)
        )

        // River / canal curve (Anhor-style!)
        val riverPath = Path().apply {
            moveTo(0f, h * 0.56f)
            cubicTo(w * 0.30f, h * 0.44f, w * 0.62f, h * 0.80f, w, h * 0.66f)
        }
        drawPath(
            path = riverPath,
            color = waterColor,
            style = Stroke(width = 48f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Buildings
        val blocks = listOf(
            Offset(w * 0.12f, h * 0.48f) to Size(w * 0.12f, h * 0.08f),
            Offset(w * 0.40f, h * 0.18f) to Size(w * 0.16f, h * 0.10f),
            Offset(w * 0.62f, h * 0.20f) to Size(w * 0.18f, h * 0.11f),
            Offset(w * 0.44f, h * 0.42f) to Size(w * 0.14f, h * 0.11f),
            Offset(w * 0.16f, h * 0.72f) to Size(w * 0.18f, h * 0.12f),
            Offset(w * 0.78f, h * 0.12f) to Size(w * 0.14f, h * 0.16f)
        )
        blocks.forEach { (pos, sz) ->
            drawRoundRect(
                color = buildingColor,
                topLeft = pos,
                size = sz,
                cornerRadius = CornerRadius(14f, 14f)
            )
        }

        // Road grid (borders first, then crisp white road fill)
        val roadSegments = listOf(
            Offset(0f, h * 0.32f) to Offset(w, h * 0.28f),
            Offset(0f, h * 0.62f) to Offset(w, h * 0.56f),
            Offset(w * 0.32f, 0f) to Offset(w * 0.28f, size.height),
            Offset(w * 0.64f, 0f) to Offset(w * 0.68f, size.height),
            Offset(0f, h * 0.10f) to Offset(w, h * 0.14f)
        )
        roadSegments.forEach { (s, e) ->
            drawLine(color = roadBorderColor, start = s, end = e, strokeWidth = 34f, cap = StrokeCap.Round)
        }
        roadSegments.forEach { (s, e) ->
            drawLine(color = roadColor, start = s, end = e, strokeWidth = 28f, cap = StrokeCap.Round)
        }

        // Route curve from Restaurant -> Customer Home
        val p0 = Offset(w * 0.20f, h * 0.28f)
        val p1 = Offset(w * 0.32f, h * 0.60f)
        val p2 = Offset(w * 0.66f, h * 0.28f)
        val p3 = Offset(w * 0.78f, h * 0.64f)

        val routePath = Path().apply {
            moveTo(p0.x, p0.y)
            cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
        }
        drawPath(
            path = routePath,
            color = EdaInk,
            style = Stroke(
                width = 10f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 16f), 0f)
            )
        )

        // Restaurant Pin
        drawCircle(color = Color.White, radius = 22f, center = p0)
        drawCircle(color = EdaYellow, radius = 16f, center = p0)
        drawCircle(color = EdaInk, radius = 7f, center = p0)

        // Customer Home Pin
        drawCircle(color = Color.White, radius = 22f, center = p3)
        drawCircle(color = EdaGreen, radius = 16f, center = p3)
        drawCircle(color = Color.White, radius = 6f, center = p3)

        // Interpolated Courier position on cubic Bezier
        val t = courierProgress.coerceIn(0f, 1f)
        val u = 1f - t
        val cx = u * u * u * p0.x + 3 * u * u * t * p1.x + 3 * u * t * t * p2.x + t * t * t * p3.x
        val cy = u * u * u * p0.y + 3 * u * u * t * p1.y + 3 * u * t * t * p2.y + t * t * t * p3.y
        val courierPos = Offset(cx, cy)

        // Animated radar pulse + courier marker
        drawCircle(color = EdaYellow.copy(alpha = pulseAlpha), radius = pulseRadius + 14f, center = courierPos)
        drawCircle(color = EdaInk, radius = 28f, center = courierPos)
        drawCircle(color = EdaYellow, radius = 22f, center = courierPos)
        drawCircle(color = EdaInk, radius = 8f, center = courierPos)
    }
}

@Composable
private fun CourierChatDialog(
    courierName: String,
    messages: List<ChatMessage>,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(courierName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Yopish")
                }
            }
        },
        text = {
            Column {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.fromCourier) Arrangement.Start else Arrangement.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (msg.fromCourier) MaterialTheme.colorScheme.surfaceVariant else EdaYellow
                            ) {
                                Text(
                                    text = msg.text,
                                    color = if (msg.fromCourier) MaterialTheme.colorScheme.onSurface else EdaInk,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Xabar yozing...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSend(draft)
                                draft = ""
                            }
                        }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EdaYellow)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Yuborish",
                                tint = EdaInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}
