package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ApprovalStatus
import com.example.data.AvailabilityStatus
import com.example.data.ClaimStatus
import com.example.data.GeoLocationState
import com.example.data.GeoUtils
import com.example.data.InventorySearchResult
import com.example.data.OwnershipStatus
import com.example.data.RADIUS_OPTIONS
import com.example.data.ShopWithDistance
import com.example.data.SuggestionStatus
import com.example.ui.theme.RatingGold
import com.example.ui.theme.StatusInStock
import com.example.ui.theme.StatusInStockBg
import com.example.ui.theme.StatusLowStock
import com.example.ui.theme.StatusLowStockBg
import com.example.ui.theme.StatusOutOfStock
import com.example.ui.theme.StatusOutOfStockBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class CategoryVisual(val icon: ImageVector, val tint: Color, val bg: Color)

fun getCategoryVisual(iconKey: String): CategoryVisual = when (iconKey) {
    "restaurant" -> CategoryVisual(Icons.Rounded.Restaurant, Color(0xFFEA580C), Color(0xFFFFEDD5))
    "grocery" -> CategoryVisual(Icons.Rounded.ShoppingBag, Color(0xFF059669), Color(0xFFD1FAE5))
    "clothing" -> CategoryVisual(Icons.Rounded.Checkroom, Color(0xFF7C3AED), Color(0xFFEDE9FE))
    "pharmacy" -> CategoryVisual(Icons.Rounded.LocalPharmacy, Color(0xFFDC2626), Color(0xFFFEE2E2))
    "hardware" -> CategoryVisual(Icons.Rounded.Build, Color(0xFF475569), Color(0xFFE2E8F0))
    "electronics" -> CategoryVisual(Icons.Rounded.PhoneAndroid, Color(0xFF2563EB), Color(0xFFDBEAFE))
    "supermarket" -> CategoryVisual(Icons.Rounded.LocalGroceryStore, Color(0xFF0D9488), Color(0xFFCCFBF1))
    "bakery" -> CategoryVisual(Icons.Rounded.BakeryDining, Color(0xFFB45309), Color(0xFFFEF3C7))
    "bookshop" -> CategoryVisual(Icons.Rounded.AutoStories, Color(0xFF4F46E5), Color(0xFFE0E7FF))
    "beauty" -> CategoryVisual(Icons.Rounded.Spa, Color(0xFFDB2777), Color(0xFFFCE7F3))
    "auto" -> CategoryVisual(Icons.Rounded.DirectionsCar, Color(0xFF0369A1), Color(0xFFE0F2FE))
    "furniture" -> CategoryVisual(Icons.Rounded.Chair, Color(0xFF854D0E), Color(0xFFFEF9C3))
    else -> CategoryVisual(Icons.Rounded.Storefront, Color(0xFF009B69), Color(0xFFE0F7EE))
}

@Composable
fun StockStatusBadge(status: AvailabilityStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        AvailabilityStatus.IN_STOCK -> StatusInStockBg to StatusInStock
        AvailabilityStatus.LOW_STOCK -> StatusLowStockBg to StatusLowStock
        AvailabilityStatus.OUT_OF_STOCK -> StatusOutOfStockBg to StatusOutOfStock
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(fg, CircleShape)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ApprovalStatusBadge(status: ApprovalStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ApprovalStatus.APPROVED -> StatusInStockBg to StatusInStock
        ApprovalStatus.PENDING -> StatusPendingBg to StatusPending
        ApprovalStatus.REJECTED -> StatusOutOfStockBg to StatusOutOfStock
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SuggestionStatusBadge(status: SuggestionStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        SuggestionStatus.APPROVED -> StatusInStockBg to StatusInStock
        SuggestionStatus.PENDING -> StatusPendingBg to StatusPending
        SuggestionStatus.MORE_INFO_REQUESTED -> StatusLowStockBg to StatusLowStock
        SuggestionStatus.REJECTED -> StatusOutOfStockBg to StatusOutOfStock
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ClaimStatusBadge(status: ClaimStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ClaimStatus.APPROVED -> StatusInStockBg to StatusInStock
        ClaimStatus.PENDING -> StatusPendingBg to StatusPending
        ClaimStatus.REJECTED -> StatusOutOfStockBg to StatusOutOfStock
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RadiusSelectorRow(
    selectedRadiusKm: Int,
    onSelectRadius: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RADIUS_OPTIONS.forEach { km ->
            val selected = selectedRadiusKm == km
            FilterChip(
                selected = selected,
                onClick = { onSelectRadius(km) },
                label = {
                    Text(
                        text = "$km km",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                    selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                ),
                modifier = Modifier.testTag("radius_chip_${km}km")
            )
        }
    }
}

@Composable
fun ShopCard(
    item: ShopWithDistance,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shop = item.shop
    val visual = getCategoryVisual(
        com.example.data.BUILT_IN_SHOP_CATEGORIES.firstOrNull { it.id == shop.categoryId }?.iconKey ?: "store"
    )
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("shop_card_${shop.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(visual.bg, MaterialTheme.colorScheme.surfaceVariant)
                        )
                    )
            ) {
                if (shop.coverPhotoUri.isNotBlank()) {
                    AsyncImage(
                        model = shop.coverPhotoUri,
                        contentDescription = "${shop.name} photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.tint.copy(alpha = 0.25f),
                        modifier = Modifier
                            .size(72.dp)
                            .align(Alignment.Center)
                    )
                }

                // Open/Closed Pill + Unclaimed badge
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (shop.openNow) StatusInStock else StatusOutOfStock,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (shop.openNow) "OPEN" else "CLOSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (shop.ownershipStatus == OwnershipStatus.UNCLAIMED.name) {
                        Surface(
                            color = StatusPendingBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "UNCLAIMED",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusPending,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Favorite IconButton (strict 48.dp touch target)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .testTag("favorite_shop_${shop.id}")
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                            tint = if (isFavorite) StatusOutOfStock else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(20.dp)
                        )
                    }
                }

                // Distance Badge
                Surface(
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = GeoUtils.formatDistanceShort(item.distanceKm),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.computedReviewCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Rating",
                                tint = RatingGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", item.computedRating),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(color = visual.bg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = shop.categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = visual.tint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${item.inStockCount} in stock",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = shop.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onNavigate,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("navigate_shop_${shop.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = "Navigate to ${shop.name}",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Directions", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun ProductOfferCard(
    result: InventorySearchResult,
    onOpenShop: () -> Unit,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inv = result.inventory
    val status = AvailabilityStatus.fromRaw(inv.availabilityStatus)

    Card(
        onClick = onOpenShop,
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_result_${inv.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = inv.productName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        inv.brand.takeIf { it.isNotBlank() },
                        inv.unit.takeIf { it.isNotBlank() },
                        inv.productCategoryName.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = GeoUtils.formatPrice(inv.price),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    StockStatusBadge(status = status)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = inv.shopName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = GeoUtils.formatDistance(result.distanceKm),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = GeoUtils.formatRelativeTime(inv.lastUpdated ?: inv.updatedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onNavigate,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = "Route to ${inv.shopName}",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Go", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    imageRes: Int? = R.drawable.img_empty_shops,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current && imageRes != null) {
        painterResource(imageRes)
    } else null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (imageRes != null) {
                AsyncImage(
                    model = imageRes,
                    contentDescription = title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Button(
                    onClick = onPrimaryAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("empty_state_primary_button")
                ) {
                    Text(primaryActionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Interactive Geo-Radar Map rendered with Compose Canvas using real GPS coordinates,
 * Haversine distances, compass bearings, pan/zoom gestures, selectable category markers,
 * dynamic radius rings, route preview lines, and one-tap Google Maps navigation handoff.
 */
@Composable
fun InteractiveGeoMap(
    userLocation: GeoLocationState,
    radiusKm: Int,
    shops: List<ShopWithDistance>,
    onSelectShop: (ShopWithDistance) -> Unit,
    onNavigateShop: (ShopWithDistance) -> Unit,
    onRecenterGps: () -> Unit,
    modifier: Modifier = Modifier
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var selectedShop by remember(shops) { mutableStateOf<ShopWithDistance?>(shops.firstOrNull()) }

    val pulseTransition = rememberInfiniteTransition(label = "gps_pulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_radius"
    )

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val ringColor = MaterialTheme.colorScheme.primary
    val bgTop = MaterialTheme.colorScheme.surfaceVariant
    val bgBottom = MaterialTheme.colorScheme.background
    val routeColor = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(0.6f, 3.2f)
                        panX = (panX + pan.x).coerceIn(-300f, 300f)
                        panY = (panY + pan.y).coerceIn(-300f, 300f)
                    }
                }
                .pointerInput(shops, radiusKm, zoom, panX, panY) {
                    detectTapGestures { tapOffset ->
                        val centerX = size.width / 2f + panX
                        val centerY = size.height / 2f + panY
                        val maxRadiusPx = (minOf(size.width, size.height) * 0.42f) * zoom
                        val hit = shops.minByOrNull { s ->
                            val frac = (s.distanceKm / radiusKm.toDouble()).coerceIn(0.0, 1.0).toFloat()
                            val rad = Math.toRadians(s.bearingDeg - 90.0)
                            val mx = centerX + (cos(rad) * frac * maxRadiusPx).toFloat()
                            val my = centerY + (sin(rad) * frac * maxRadiusPx).toFloat()
                            hypot((tapOffset.x - mx).toDouble(), (tapOffset.y - my).toDouble())
                        }
                        if (hit != null) {
                            val frac = (hit.distanceKm / radiusKm.toDouble()).coerceIn(0.0, 1.0).toFloat()
                            val rad = Math.toRadians(hit.bearingDeg - 90.0)
                            val mx = centerX + (cos(rad) * frac * maxRadiusPx).toFloat()
                            val my = centerY + (sin(rad) * frac * maxRadiusPx).toFloat()
                            if (hypot((tapOffset.x - mx).toDouble(), (tapOffset.y - my).toDouble()) <= 64f) {
                                selectedShop = hit
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f + panX, size.height / 2f + panY)
                val maxRadiusPx = (minOf(size.width, size.height) * 0.42f) * zoom

                // Topographic street grid lines
                val step = 48.dp.toPx() * zoom.coerceIn(0.75f, 1.8f)
                var gx = center.x % step
                while (gx < size.width) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += step
                }
                var gy = center.y % step
                while (gy < size.height) {
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += step
                }

                // Concentric radius rings (25%, 50%, 75%, 100%)
                drawCircle(
                    color = ringColor.copy(alpha = 0.08f),
                    radius = maxRadiusPx,
                    center = center
                )
                listOf(0.33f, 0.66f, 1f).forEachIndexed { idx, factor ->
                    drawCircle(
                        color = ringColor.copy(alpha = if (idx == 2) 0.65f else 0.28f),
                        radius = maxRadiusPx * factor,
                        center = center,
                        style = Stroke(
                            width = if (idx == 2) 3f else 1.5f,
                            pathEffect = if (idx < 2) PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) else null
                        )
                    )
                }

                // Route preview line to selected shop
                selectedShop?.let { sel ->
                    val frac = (sel.distanceKm / radiusKm.toDouble()).coerceIn(0.0, 1.0).toFloat()
                    val rad = Math.toRadians(sel.bearingDeg - 90.0)
                    val dest = Offset(
                        center.x + (cos(rad) * frac * maxRadiusPx).toFloat(),
                        center.y + (sin(rad) * frac * maxRadiusPx).toFloat()
                    )
                    drawLine(
                        color = routeColor,
                        start = center,
                        end = dest,
                        strokeWidth = 5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    )
                }

                // Shop Markers colored by category
                shops.forEach { s ->
                    val frac = (s.distanceKm / radiusKm.toDouble()).coerceIn(0.0, 1.0).toFloat()
                    val rad = Math.toRadians(s.bearingDeg - 90.0)
                    val pt = Offset(
                        center.x + (cos(rad) * frac * maxRadiusPx).toFloat(),
                        center.y + (sin(rad) * frac * maxRadiusPx).toFloat()
                    )
                    val iconKey = com.example.data.BUILT_IN_SHOP_CATEGORIES
                        .firstOrNull { it.id == s.shop.categoryId }?.iconKey ?: "store"
                    val markerColor = getCategoryVisual(iconKey).tint
                    val isSel = selectedShop?.shop?.id == s.shop.id

                    drawCircle(
                        color = Color.White,
                        radius = if (isSel) 24f else 17f,
                        center = pt
                    )
                    drawCircle(
                        color = markerColor,
                        radius = if (isSel) 18f else 12f,
                        center = pt
                    )
                    if (isSel) {
                        drawCircle(
                            color = markerColor.copy(alpha = 0.25f),
                            radius = 34f,
                            center = pt
                        )
                    }
                }

                // Animated GPS user pulse
                drawCircle(
                    color = routeColor.copy(alpha = (1f - pulseProgress) * 0.45f),
                    radius = 12f + (pulseProgress * 44f),
                    center = center
                )
                drawCircle(Color.White, radius = 14f, center = center)
                drawCircle(routeColor, radius = 9f, center = center)
            }

            // Radius & compass top chip
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$radiusKm km radius • ${shops.size} shops",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Map zoom & recenter controls (48.dp touch targets)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)) {
                    IconButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(3.2f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                    }
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)) {
                    IconButton(onClick = { zoom = (zoom / 1.25f).coerceAtLeast(0.6f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                    }
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)) {
                    IconButton(onClick = {
                        panX = 0f; panY = 0f; zoom = 1f; onRecenterGps()
                    }) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "Recenter GPS")
                    }
                }
            }

            // N compass label
            Surface(
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "N ↑",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Selected Shop Popup Card below Map
        selectedShop?.let { sel ->
            Surface(
                onClick = { onSelectShop(sel) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = sel.shop.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${sel.shop.categoryName} • ${GeoUtils.formatDistance(sel.distanceKm)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${sel.inStockCount} products available",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onNavigateShop(sel) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Navigate", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun LocationPickerDialog(
    current: GeoLocationState,
    onDismiss: () -> Unit,
    onUseGps: () -> Unit,
    onSelectLocation: (GeoLocationState) -> Unit
) {
    var customLabel by remember { mutableStateOf("") }
    var customLat by remember { mutableStateOf(current.latitude.toString()) }
    var customLng by remember { mutableStateOf(current.longitude.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Location", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        onUseGps()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use Current GPS Location")
                }

                Text(
                    "Or choose a town / city:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GeoUtils.MANUAL_LOCATION_PRESETS.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { preset ->
                                OutlinedButton(
                                    onClick = {
                                        onSelectLocation(preset)
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    "Custom coordinates:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("Area name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customLat,
                        onValueChange = { customLat = it; errorMsg = null },
                        label = { Text("Latitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customLng,
                        onValueChange = { customLng = it; errorMsg = null },
                        label = { Text("Longitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val lat = customLat.toDoubleOrNull()
                val lng = customLng.toDoubleOrNull()
                if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
                    errorMsg = "Enter valid latitude (-90..90) and longitude (-180..180)"
                } else {
                    onSelectLocation(
                        GeoLocationState(
                            latitude = lat,
                            longitude = lng,
                            label = customLabel.trim().ifBlank { "Custom Pin" },
                            isLiveGps = false
                        )
                    )
                    onDismiss()
                }
            }) {
                Text("Set Custom")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
