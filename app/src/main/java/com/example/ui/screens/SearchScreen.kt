package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.AvailabilityStatus
import com.example.data.GeoLocationState
import com.example.data.GeoUtils
import com.example.data.InventorySearchResult
import com.example.data.ProductSortOption
import com.example.data.SearchHistoryEntry
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductOfferCard
import com.example.ui.components.RadiusSelectorRow

@Composable
fun SearchScreen(
    query: String,
    radiusKm: Int,
    location: GeoLocationState,
    availabilityFilter: AvailabilityStatus?,
    maxPriceFilter: Double?,
    sortOption: ProductSortOption,
    results: List<InventorySearchResult>,
    inventoryUiState: UiState<*>,
    searchHistory: List<SearchHistoryEntry>,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onSelectRadius: (Int) -> Unit,
    onSelectAvailability: (AvailabilityStatus?) -> Unit,
    onSelectMaxPrice: (Double?) -> Unit,
    onSelectSort: (ProductSortOption) -> Unit,
    onOpenShop: (String) -> Unit,
    onOpenOwnerRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val priceOptions = listOf(null to "Any Price", 500.0 to "≤ Rs. 500", 1500.0 to "≤ Rs. 1,500", 5000.0 to "≤ Rs. 5,000")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sticky Search Header & Filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Product Search",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search product, brand, or category...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        onSubmitSearch()
                        focusManager.clearFocus()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_search_input")
            )

            // Radius chips
            RadiusSelectorRow(
                selectedRadiusKm = radiusKm,
                onSelectRadius = onSelectRadius
            )

            // Availability & Sort Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProductSortOption.entries.forEach { opt ->
                    FilterChip(
                        selected = sortOption == opt,
                        onClick = { onSelectSort(opt) },
                        label = { Text(opt.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.testTag("sort_${opt.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvailabilityStatus.entries.forEach { status ->
                    FilterChip(
                        selected = availabilityFilter == status,
                        onClick = { onSelectAvailability(status) },
                        label = { Text(status.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
                priceOptions.forEach { (limit, label) ->
                    FilterChip(
                        selected = maxPriceFilter == limit,
                        onClick = { onSelectMaxPrice(limit) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        // Results List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Recent Search History Chips
            if (query.isBlank() && searchHistory.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Recent Searches",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            searchHistory.distinctBy { it.queryText.lowercase() }.take(8).forEach { entry ->
                                AssistChip(
                                    onClick = {
                                        onQueryChange(entry.queryText)
                                        onSubmitSearch()
                                    },
                                    label = { Text(entry.queryText) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Results count summary
            item {
                val summary = if (query.isBlank()) {
                    "${results.size} live inventory items within $radiusKm km of ${location.label}"
                } else {
                    "${results.size} match${if (results.size == 1) "" else "es"} for \"$query\" within $radiusKm km"
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (inventoryUiState) {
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
                            title = "Search unavailable",
                            subtitle = inventoryUiState.message,
                            imageRes = null
                        )
                    }
                }
                is UiState.Success -> {
                    if (results.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = if (query.isBlank()) "No live inventory yet" else "No shops have \"$query\" nearby",
                                subtitle = "Try expanding your radius up to 20 km, removing filters, or add products from your own shop dashboard.",
                                primaryActionLabel = "Register Your Shop",
                                onPrimaryAction = onOpenOwnerRegister
                            )
                        }
                    } else {
                        items(results, key = { it.inventory.id }) { res ->
                            ProductOfferCard(
                                result = res,
                                onOpenShop = { onOpenShop(res.inventory.shopId) },
                                onNavigate = {
                                    GeoUtils.openGoogleMapsNavigation(
                                        context,
                                        res.inventory.shopLat,
                                        res.inventory.shopLng,
                                        res.inventory.shopName
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
