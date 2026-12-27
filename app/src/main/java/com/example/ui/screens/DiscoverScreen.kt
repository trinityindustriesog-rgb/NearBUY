package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CategoryDisplay
import com.example.data.FavoriteShop
import com.example.data.GeoLocationState
import com.example.data.GeoUtils
import com.example.data.ShopWithDistance
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InteractiveGeoMap
import com.example.ui.components.LocationPickerDialog
import com.example.ui.components.RadiusSelectorRow
import com.example.ui.components.ShopCard
import com.example.ui.components.getCategoryVisual

@Composable
fun DiscoverScreen(
    location: GeoLocationState,
    radiusKm: Int,
    isLocating: Boolean,
    categories: List<CategoryDisplay>,
    selectedCategoryId: String?,
    showMapView: Boolean,
    nearbyShops: List<ShopWithDistance>,
    shopsUiState: UiState<*>,
    favorites: List<FavoriteShop>,
    onSelectRadius: (Int) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onToggleMapView: (Boolean) -> Unit,
    onRequestGps: () -> Unit,
    onSelectManualLocation: (GeoLocationState) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenShopDetail: (String) -> Unit,
    onToggleFavorite: (ShopWithDistance, Boolean) -> Unit,
    onOpenOwnerRegister: () -> Unit,
    onSuggestShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showLocationDialog by remember { mutableStateOf(false) }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRequestGps()
        } else {
            showLocationDialog = true
        }
    }

    val favoriteIds = remember(favorites) { favorites.map { it.shopId }.toSet() }
    val recommendedShops = remember(nearbyShops) {
        nearbyShops.sortedWith(
            compareByDescending<ShopWithDistance> { it.computedRating }
                .thenByDescending { it.inStockCount }
                .thenBy { it.distanceKm }
        ).take(5)
    }

    val heroPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_discover)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header + Location Selector
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Custom Brand Logo (clean white surface ensures contrast in dark mode too)
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("brand_logo_header")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_nearbuy_logo),
                            contentDescription = "NearBuy",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(40.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Location Selector Pill
                    Surface(
                        onClick = { showLocationDialog = true },
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("location_selector_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (location.isLiveGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = location.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(120.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Change location",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Search Bar CTA: "What are you looking for?"
                Surface(
                    onClick = onOpenSearch,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("home_search_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "What are you looking for?",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Filter products",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Radius Selector Row
                RadiusSelectorRow(
                    selectedRadiusKm = radiusKm,
                    onSelectRadius = onSelectRadius
                )
            }
        }

        // Hero Discovery Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_discover,
                    contentDescription = "Discover nearby local shops",
                    placeholder = heroPainter,
                    error = heroPainter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xD90A2540),
                                    Color(0x400A2540),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${nearbyShops.size} shops within $radiusKm km",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Live inventory prices • Zero guesswork",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Shop Categories (12+ icon grid horizontal carousel of 2-row tiles)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Browse Categories",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (selectedCategoryId != null) {
                        TextButton(onClick = { onSelectCategory(null) }) {
                            Text("Clear filter")
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(categories, key = { it.id }) { cat ->
                        val visual = getCategoryVisual(cat.iconKey)
                        val selected = selectedCategoryId == cat.id
                        Surface(
                            onClick = { onSelectCategory(cat.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) visual.bg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) visual.tint else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .width(102.dp)
                                .testTag("category_tile_${cat.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = visual.bg,
                                    shape = CircleShape,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = visual.icon,
                                            contentDescription = cat.name,
                                            tint = visual.tint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    minLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Map / List Toggle Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (showMapView) "Discovery Map" else "Nearby Shops",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Within $radiusKm km of ${location.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showMapView,
                        onClick = { onToggleMapView(false) },
                        label = { Text("List") },
                        leadingIcon = {
                            Icon(Icons.Rounded.List, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("toggle_list_view")
                    )
                    FilterChip(
                        selected = showMapView,
                        onClick = { onToggleMapView(true) },
                        label = { Text("Map") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("toggle_map_view")
                    )
                }
            }
        }

        // Interactive Geo-Map view
        if (showMapView) {
            item {
                InteractiveGeoMap(
                    userLocation = location,
                    radiusKm = radiusKm,
                    shops = nearbyShops,
                    onSelectShop = { onOpenShopDetail(it.shop.id) },
                    onNavigateShop = {
                        GeoUtils.openGoogleMapsNavigation(
                            context,
                            it.shop.latitude,
                            it.shop.longitude,
                            it.shop.name
                        )
                    },
                    onRecenterGps = {
                        locationPermLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Loading / Error / Empty / Shop List States
        when (shopsUiState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateView(
                        title = "Couldn't load shops",
                        subtitle = shopsUiState.message,
                        imageRes = null,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
            is UiState.Success -> {
                if (nearbyShops.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            EmptyStateView(
                                title = "No shops in this area yet",
                                subtitle = "Expand your search radius, change location, suggest a local shop you know, or register your own business.",
                                primaryActionLabel = "Suggest a Missing Shop",
                                onPrimaryAction = onSuggestShop
                            )
                            TextButton(
                                onClick = onOpenOwnerRegister,
                                modifier = Modifier.testTag("discover_register_own_shop_cta")
                            ) {
                                Text("Own a business? Register your shop")
                            }
                        }
                    }
                } else {
                    items(nearbyShops, key = { it.shop.id }) { item ->
                        ShopCard(
                            item = item,
                            isFavorite = item.shop.id in favoriteIds,
                            onToggleFavorite = { onToggleFavorite(item, item.shop.id in favoriteIds) },
                            onClick = { onOpenShopDetail(item.shop.id) },
                            onNavigate = {
                                GeoUtils.openGoogleMapsNavigation(
                                    context,
                                    item.shop.latitude,
                                    item.shop.longitude,
                                    item.shop.name
                                )
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // Recommended Shops Carousel
                    if (recommendedShops.size >= 2) {
                        item {
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Recommended Near You",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(recommendedShops, key = { "rec_${it.shop.id}" }) { rec ->
                                        ShopCard(
                                            item = rec,
                                            isFavorite = rec.shop.id in favoriteIds,
                                            onToggleFavorite = {
                                                onToggleFavorite(rec, rec.shop.id in favoriteIds)
                                            },
                                            onClick = { onOpenShopDetail(rec.shop.id) },
                                            onNavigate = {
                                                GeoUtils.openGoogleMapsNavigation(
                                                    context,
                                                    rec.shop.latitude,
                                                    rec.shop.longitude,
                                                    rec.shop.name
                                                )
                                            },
                                            modifier = Modifier.width(280.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLocationDialog) {
        LocationPickerDialog(
            current = location,
            onDismiss = { showLocationDialog = false },
            onUseGps = {
                locationPermLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onSelectLocation = onSelectManualLocation
        )
    }
}
