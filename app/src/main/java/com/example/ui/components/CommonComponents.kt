package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.model.BrandedStoreTile
import com.example.data.model.CouponOffer
import kotlinx.coroutines.Dispatchers
import com.example.data.model.Vendor
import com.example.ui.theme.EdaAmber
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaGreenSoft
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow

fun formatSum(amount: Int): String {
    val isNeg = amount < 0
    val digits = kotlin.math.abs(amount).toString()
    val sb = StringBuilder()
    for (i in digits.indices) {
        val fromEnd = digits.length - i
        sb.append(digits[i])
        if (fromEnd > 1 && (fromEnd - 1) % 3 == 0) {
            sb.append(' ')
        }
    }
    val prefix = if (isNeg) "−" else ""
    return "$prefix$sb so'm"
}

@Composable
fun AsyncDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderIcon: ImageVector = Icons.Rounded.Restaurant
) {
    if (resId == 0) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Icon(
                imageVector = placeholderIcon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(28.dp)
            )
        }
        return
    }
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    val request = remember(resId, context) {
        ImageRequest.Builder(context)
            .data(resId)
            .precision(Precision.INEXACT)
            .dispatcher(Dispatchers.IO)
            .crossfade(false)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun AsyncMediaImage(
    imageUri: String?,
    @DrawableRes fallbackResId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderIcon: ImageVector = Icons.Rounded.Restaurant
) {
    val hasUri = !imageUri.isNullOrBlank()
    if (!hasUri && fallbackResId == 0) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Icon(
                imageVector = placeholderIcon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(34.dp)
            )
        }
        return
    }
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current && fallbackResId != 0) {
        painterResource(fallbackResId)
    } else {
        null
    }
    val modelData: Any = remember(imageUri, fallbackResId) {
        if (hasUri) imageUri!! else fallbackResId
    }
    val request = remember(modelData, fallbackResId, context) {
        ImageRequest.Builder(context)
            .data(modelData)
            .apply { if (fallbackResId != 0) error(fallbackResId) }
            .precision(Precision.INEXACT)
            .dispatcher(Dispatchers.IO)
            .crossfade(true)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun VendorCard(
    vendor: Vendor,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pickupMode: Boolean = false
) {
    val heartScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.22f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "heart_scale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vendor_card_${vendor.id}")
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9.2f)
            ) {
                AsyncMediaImage(
                    imageUri = vendor.heroImageUri,
                    fallbackResId = vendor.heroImageRes,
                    contentDescription = vendor.name,
                    modifier = Modifier.fillMaxSize()
                )

                // Soft bottom scrim
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )

                // Top-left video-style stacked discount badge + promo code pill!
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (pickupMode) {
                        if (vendor.promoBadgeAmount != null) {
                            Surface(shape = RoundedCornerShape(10.dp), color = EdaGreen) {
                                Text(
                                    text = vendor.promoBadgeAmount,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (vendor.promoBadgeCode != null) {
                            Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.96f)) {
                                Text(
                                    text = vendor.promoBadgeCode,
                                    color = EdaInk,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    } else if (vendor.promoBadgeAmount != null) {
                        Surface(shape = RoundedCornerShape(10.dp), color = EdaGreen) {
                            Text(
                                text = vendor.promoBadgeAmount,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        if (vendor.promoBadgeCode != null) {
                            Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.96f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = vendor.promoBadgeCode,
                                        color = EdaInk,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    } else if (vendor.discountPercent != null) {
                        Surface(shape = RoundedCornerShape(50), color = EdaRed) {
                            Text(
                                text = "−${vendor.discountPercent}%",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Top-right favorite heart button (48dp touch target)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("favorite_btn_${vendor.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.34f))
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Sevimlilarga qo'shish",
                                tint = if (isFavorite) EdaRed else Color.White,
                                modifier = Modifier
                                    .size(20.dp)
                                    .scale(heartScale)
                            )
                        }
                    }
                }

                // Bottom-left ETA / Closing Soon badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ElectricBolt,
                            contentDescription = null,
                            tint = EdaYellow,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (pickupMode) "${vendor.distanceKm} • ${vendor.etaMin} daq" else "${vendor.etaMin}–${vendor.etaMax} daq",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = vendor.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = EdaInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f", vendor.rating),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (pickupMode) "${vendor.distanceKm} • ${vendor.etaMin} daq" else "${vendor.etaMin} – ${vendor.etaMax} daqiqa",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = vendor.cuisine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (vendor.deliveryFee == 0 || pickupMode || vendor.promoText != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EdaGreen
                    ) {
                        Text(
                            text = when {
                                pickupMode -> "Olib ketishda −15%"
                                vendor.deliveryFee == 0 -> "Bepul yetkazish"
                                else -> vendor.promoText ?: "Aksiya"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GreenCouponCard(
    coupon: CouponOffer,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = if (coupon.isDarkText) EdaInk else Color.White
    Box(
        modifier = modifier
            .width(172.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(coupon.bgStart, coupon.bgEnd)))
            .clickable { onCopy(coupon.code) }
            .padding(14.dp)
            .testTag("coupon_card_${coupon.code}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = coupon.discountTitle,
                    color = textColor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = coupon.conditionText,
                    color = textColor.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = if (coupon.isDarkText) 0.14f else 0.25f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = coupon.code,
                        color = textColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Nusxa olish",
                        tint = textColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RatingPill(
    rating: Double,
    reviewCount: Int? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = EdaAmber,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = if (reviewCount != null) {
                    String.format(java.util.Locale.US, "%.1f (%d)", rating, reviewCount)
                } else {
                    String.format(java.util.Locale.US, "%.1f", rating)
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun FloatingCartPill(
    itemCount: Int,
    vendorName: String,
    totalPrice: Int,
    etaRange: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("floating_cart_button"),
        shape = RoundedCornerShape(18.dp),
        color = EdaYellow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EdaInk)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "$itemCount",
                        color = EdaYellow,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Savatcha • $etaRange",
                        color = EdaInk,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = vendorName,
                        color = EdaInk.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            AnimatedContent(
                targetState = formatSum(totalPrice),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "cart_total"
            ) { formatted ->
                Text(
                    text = formatted,
                    color = EdaInk,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun QuantityStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = EdaYellow
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(if (compact) 36.dp else 44.dp)
                    .clickable(onClick = onDecrement)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Kamaytirish",
                    tint = EdaInk,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = quantity.toString(),
                color = EdaInk,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(if (compact) 36.dp else 44.dp)
                    .clickable(onClick = onIncrement)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Ko'paytirish",
                    tint = EdaInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EdaYellow,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onAction)
            ) {
                Text(
                    text = actionLabel,
                    color = EdaInk,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
fun BrandedStoreTileCard(
    tile: BrandedStoreTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = remember(tile.bgColor) {
        Brush.linearGradient(
            colors = listOf(
                tile.bgColor,
                tile.bgColor.copy(
                    red = (tile.bgColor.red * 0.78f).coerceIn(0f, 1f),
                    green = (tile.bgColor.green * 0.78f).coerceIn(0f, 1f),
                    blue = (tile.bgColor.blue * 0.78f).coerceIn(0f, 1f)
                )
            )
        )
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("store_tile_${tile.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(bgBrush)
        ) {
            // Subtle decorative shine ring in background
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = size.minDimension * 0.62f,
                    center = Offset(size.width * 0.88f, size.height * 0.15f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.minDimension * 0.48f,
                    center = Offset(size.width * 0.12f, size.height * 0.92f)
                )
            }

            // Center crisp vector brand logo mark + wordmark
            StoreLogoMark(
                tile = tile,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )

            if (tile.badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF141418).copy(alpha = 0.84f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = tile.badgeText,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = tile.etaLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun StoreLogoMark(
    tile: BrandedStoreTile,
    modifier: Modifier = Modifier
) {
    val key = tile.id.lowercase()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when {
            key.contains("korzinka") -> {
                // Iconic shopping basket emblem + lowercase wordmark
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                        val w = size.width
                        val h = size.height
                        val basketPath = Path().apply {
                            moveTo(w * 0.10f, h * 0.44f)
                            lineTo(w * 0.90f, h * 0.44f)
                            lineTo(w * 0.78f, h * 0.90f)
                            lineTo(w * 0.22f, h * 0.90f)
                            close()
                        }
                        drawPath(basketPath, color = Color(0xFFDC2626))
                        drawLine(
                            color = Color(0xFFDC2626),
                            start = Offset(w * 0.26f, h * 0.44f),
                            end = Offset(w * 0.42f, h * 0.12f),
                            strokeWidth = w * 0.11f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFDC2626),
                            start = Offset(w * 0.74f, h * 0.44f),
                            end = Offset(w * 0.58f, h * 0.12f),
                            strokeWidth = w * 0.11f,
                            cap = StrokeCap.Round
                        )
                        drawRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.34f, h * 0.56f),
                            size = Size(w * 0.08f, h * 0.22f)
                        )
                        drawRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.58f, h * 0.56f),
                            size = Size(w * 0.08f, h * 0.22f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "korzinka",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1
                )
            }

            key.contains("makro") -> {
                // Bold M badge inside crisp white circle + makro wordmark
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                            val w = size.width
                            val h = size.height
                            val path = Path().apply {
                                moveTo(w * 0.10f, h * 0.86f)
                                lineTo(w * 0.10f, h * 0.16f)
                                lineTo(w * 0.50f, h * 0.58f)
                                lineTo(w * 0.90f, h * 0.16f)
                                lineTo(w * 0.90f, h * 0.86f)
                            }
                            drawPath(
                                path = path,
                                color = Color(0xFF21A038),
                                style = Stroke(width = w * 0.19f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "makro",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.2.sp,
                    maxLines = 1
                )
            }

            key.contains("havas") -> {
                // Leaf & sprout emblem + HAVAS serif wordmark
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF4ADE80).copy(alpha = 0.22f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                        val w = size.width
                        val h = size.height
                        val leaf = Path().apply {
                            moveTo(w * 0.16f, h * 0.84f)
                            quadraticTo(w * 0.10f, h * 0.14f, w * 0.86f, h * 0.14f)
                            quadraticTo(w * 0.86f, h * 0.86f, w * 0.16f, h * 0.84f)
                            close()
                        }
                        drawPath(leaf, color = Color(0xFFFDE047))
                        drawLine(
                            color = Color(0xFF14532D),
                            start = Offset(w * 0.22f, h * 0.78f),
                            end = Offset(w * 0.72f, h * 0.28f),
                            strokeWidth = w * 0.09f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "HAVAS",
                    color = Color(0xFFFDE047),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                    maxLines = 1
                )
            }

            key.contains("bi1") -> {
                // Vibrant circular emblem with crisp bi1 typography
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "bi",
                                color = Color(0xFFE11D48),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1).sp
                            )
                            Text(
                                text = "1",
                                color = Color(0xFF141418),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "supermarket",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            key.contains("baraka") -> {
                // Market awning emblem + Baraka wordmark
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val w = size.width
                        val h = size.height
                        drawRoundRect(
                            color = Color(0xFF0F766E),
                            topLeft = Offset(w * 0.08f, h * 0.44f),
                            size = Size(w * 0.84f, h * 0.46f),
                            cornerRadius = CornerRadius(w * 0.1f)
                        )
                        val roof = Path().apply {
                            moveTo(w * 0.04f, h * 0.46f)
                            lineTo(w * 0.20f, h * 0.14f)
                            lineTo(w * 0.80f, h * 0.14f)
                            lineTo(w * 0.96f, h * 0.46f)
                            close()
                        }
                        drawPath(roof, color = Color(0xFFF59E0B))
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.36f, h * 0.56f),
                            size = Size(w * 0.28f, h * 0.34f),
                            cornerRadius = CornerRadius(w * 0.06f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Baraka",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = 1
                )
            }

            key.contains("carrefour") -> {
                // Iconic twin chevron diamond mark on crisp white pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(width = 48.dp, height = 34.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp)) {
                        val w = size.width
                        val h = size.height
                        val leftChev = Path().apply {
                            moveTo(w * 0.05f, h * 0.50f)
                            lineTo(w * 0.44f, h * 0.06f)
                            lineTo(w * 0.44f, h * 0.34f)
                            lineTo(w * 0.27f, h * 0.50f)
                            lineTo(w * 0.44f, h * 0.66f)
                            lineTo(w * 0.44f, h * 0.94f)
                            close()
                        }
                        val rightChev = Path().apply {
                            moveTo(w * 0.95f, h * 0.50f)
                            lineTo(w * 0.56f, h * 0.06f)
                            lineTo(w * 0.56f, h * 0.34f)
                            lineTo(w * 0.73f, h * 0.50f)
                            lineTo(w * 0.56f, h * 0.66f)
                            lineTo(w * 0.56f, h * 0.94f)
                            close()
                        }
                        drawPath(leftChev, color = Color(0xFFDC2626))
                        drawPath(rightChev, color = Color(0xFF1D4ED8))
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Carrefour",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1
                )
            }

            tile.isPharmacy -> {
                // Clean medical cross emblem for pharmacies
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val w = size.width
                        val h = size.height
                        drawRoundRect(
                            color = tile.bgColor,
                            topLeft = Offset(w * 0.35f, h * 0.04f),
                            size = Size(w * 0.30f, h * 0.92f),
                            cornerRadius = CornerRadius(w * 0.12f)
                        )
                        drawRoundRect(
                            color = tile.bgColor,
                            topLeft = Offset(w * 0.04f, h * 0.35f),
                            size = Size(w * 0.92f, h * 0.30f),
                            cornerRadius = CornerRadius(w * 0.12f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = tile.name,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            else -> {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tile.name.take(1).uppercase(),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = tile.name,
                    color = tile.textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
