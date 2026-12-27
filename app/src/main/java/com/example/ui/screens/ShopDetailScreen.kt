package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AvailabilityStatus
import com.example.data.BUILT_IN_SHOP_CATEGORIES
import com.example.data.ClaimStatus
import com.example.data.GeoLocationState
import com.example.data.GeoUtils
import com.example.data.OwnershipClaim
import com.example.data.OwnershipStatus
import com.example.data.Review
import com.example.data.Shop
import com.example.data.ShopInventory
import com.example.ui.components.ClaimShopDialog
import com.example.ui.components.ClaimStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StockStatusBadge
import com.example.ui.components.getCategoryVisual
import com.example.ui.theme.RatingGold
import com.example.ui.theme.StatusInStock
import com.example.ui.theme.StatusOutOfStock
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailScreen(
    shop: Shop,
    userLocation: GeoLocationState,
    inventory: List<ShopInventory>,
    reviews: List<Review>,
    isFavorite: Boolean,
    isBusy: Boolean,
    existingClaim: OwnershipClaim? = null,
    defaultEmail: String = "",
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSubmitReview: (Int, String, () -> Unit) -> Unit,
    onSubmitClaim: (String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _ -> }
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showReviewDialog by remember { mutableStateOf(false) }
    var showClaimDialog by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }

    val distanceKm = remember(shop, userLocation) {
        GeoUtils.haversineKm(userLocation.latitude, userLocation.longitude, shop.latitude, shop.longitude)
    }
    val visual = getCategoryVisual(
        BUILT_IN_SHOP_CATEGORIES.firstOrNull { it.id == shop.categoryId }?.iconKey ?: "store"
    )
    val filteredInventory = remember(inventory, filterQuery) {
        if (filterQuery.isBlank()) inventory
        else inventory.filter {
            it.productName.contains(filterQuery, ignoreCase = true) ||
                it.brand.contains(filterQuery, ignoreCase = true) ||
                it.productCategoryName.contains(filterQuery, ignoreCase = true)
        }
    }
    val avgRating = remember(reviews) {
        if (reviews.isEmpty()) 0.0 else reviews.map { it.rating }.average()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(shop.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("shop_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("shop_detail_favorite")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                            tint = if (isFavorite) StatusOutOfStock else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cover banner + logo
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(Brush.linearGradient(listOf(visual.bg, MaterialTheme.colorScheme.surfaceVariant)))
                ) {
                    if (shop.coverPhotoUri.isNotBlank()) {
                        AsyncImage(
                            model = shop.coverPhotoUri,
                            contentDescription = "${shop.name} cover",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = null,
                            tint = visual.tint.copy(alpha = 0.28f),
                            modifier = Modifier
                                .size(92.dp)
                                .align(Alignment.Center)
                        )
                    }
                    Surface(
                        color = if (shop.openNow) StatusInStock else StatusOutOfStock,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = if (shop.openNow) "OPEN NOW" else "CLOSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Shop Info Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(shop.name, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    shop.categoryName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = visual.tint
                                )
                            }
                            if (reviews.isNotEmpty()) {
                                Surface(
                                    color = RatingGold.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = RatingGold, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", avgRating)} (${reviews.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (shop.description.isNotBlank()) {
                            Text(
                                shop.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        InfoRow(Icons.Rounded.LocationOn, "${shop.address} • ${GeoUtils.formatDistance(distanceKm)}")
                        InfoRow(Icons.Rounded.Schedule, "Hours: ${shop.openingHours}")
                        if (shop.phone.isNotBlank()) InfoRow(Icons.Rounded.Call, shop.phone)
                        if (shop.contactEmail.isNotBlank()) InfoRow(Icons.Rounded.Email, shop.contactEmail)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    GeoUtils.openGoogleMapsNavigation(
                                        context,
                                        shop.latitude,
                                        shop.longitude,
                                        shop.name
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("shop_detail_directions"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Directions")
                            }
                            if (shop.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { GeoUtils.openDialer(context, shop.phone) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call Shop")
                                }
                            }
                        }
                    }
                }
            }

            // Unclaimed Shop Ownership Claim Banner
            if (shop.ownershipStatus == OwnershipStatus.UNCLAIMED.name) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusPendingBg),
                        border = BorderStroke(1.dp, StatusPending.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Unclaimed Community Listing",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusPending
                                )
                                existingClaim?.let {
                                    ClaimStatusBadge(ClaimStatus.fromRaw(it.status))
                                }
                            }
                            Text(
                                text = if (existingClaim != null) {
                                    "You have already submitted an ownership claim for this listing. Admin review is in progress."
                                } else {
                                    "Is this your business? Submit proof of ownership for admin verification to manage this shop and its inventory."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                enabled = existingClaim == null && !isBusy,
                                onClick = { showClaimDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("claim_this_shop_button")
                            ) {
                                Text(
                                    if (existingClaim != null) "Claim Submitted (${ClaimStatus.fromRaw(existingClaim.status).label})"
                                    else "Claim This Shop"
                                )
                            }
                        }
                    }
                }
            }

            // Live Inventory Section
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Available Inventory (${inventory.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (inventory.isNotEmpty()) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            label = { Text("Filter products in this shop") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (filteredInventory.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No inventory listed",
                        subtitle = "This business hasn't published matching products yet.",
                        imageRes = null,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(filteredInventory, key = { it.id }) { item ->
                    val status = AvailabilityStatus.fromRaw(item.availabilityStatus)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.productName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    listOfNotNull(item.brand.takeIf { it.isNotBlank() }, item.unit.takeIf { it.isNotBlank() }).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    GeoUtils.formatRelativeTime(item.lastUpdated ?: item.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    GeoUtils.formatPrice(item.price),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                StockStatusBadge(status)
                            }
                        }
                    }
                }
            }

            // Reviews Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customer Reviews (${reviews.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TextButton(
                        onClick = { showReviewDialog = true },
                        modifier = Modifier.testTag("write_review_button")
                    ) {
                        Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Write Review")
                    }
                }
            }

            if (reviews.isEmpty()) {
                item {
                    Text(
                        text = "No reviews yet. Be the first to review ${shop.name}!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(reviews, key = { it.id }) { review ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(review.userName, style = MaterialTheme.typography.labelLarge)
                                Row {
                                    repeat(5) { idx ->
                                        Icon(
                                            imageVector = if (idx < review.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = null,
                                            tint = RatingGold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            if (review.comment.isNotBlank()) {
                                Text(
                                    review.comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate ${shop.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "$star stars",
                                    tint = RatingGold,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it.take(500) },
                        label = { Text("Share your experience (optional)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onSubmitReview(rating, comment) {
                            showReviewDialog = false
                        }
                    }
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClaimDialog) {
        ClaimShopDialog(
            shop = shop,
            defaultEmail = defaultEmail,
            isBusy = isBusy,
            onDismiss = { showClaimDialog = false },
            onSubmit = { role, phone, email, notes, photoUri ->
                onSubmitClaim(role, phone, email, notes, photoUri) {
                    showClaimDialog = false
                }
            }
        )
    }
}

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = CircleShape,
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
