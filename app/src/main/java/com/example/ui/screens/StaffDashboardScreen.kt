package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AvailabilityStatus
import com.example.data.GeoUtils
import com.example.data.Shop
import com.example.data.ShopInventory
import com.example.data.ShopInvite
import com.example.data.ShopStaff
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StockStatusBadge

@Composable
fun StaffDashboardScreen(
    assignments: List<ShopStaff>,
    pendingInvites: List<ShopInvite>,
    approvedShops: List<Shop>,
    approvedInventory: List<ShopInventory>,
    isBusy: Boolean,
    onAcceptInvite: (ShopInvite) -> Unit,
    onToggleShopOpen: (String, Boolean) -> Unit,
    onUpdateInventoryFull: (ShopInventory, Double, Long, AvailabilityStatus, () -> Unit) -> Unit,
    onUpdatePriceOnly: (ShopInventory, Double, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val assignmentByShop = remember(assignments) { assignments.associateBy { it.shopId } }
    val assignedShops = remember(approvedShops, assignmentByShop) {
        approvedShops.filter { it.id in assignmentByShop.keys }
    }
    val staffInventory = remember(approvedInventory, assignmentByShop) {
        approvedInventory.filter { it.shopId in assignmentByShop.keys }
            .sortedBy { it.productName.lowercase() }
    }

    var fullEditTarget by remember { mutableStateOf<ShopInventory?>(null) }
    var priceOnlyTarget by remember { mutableStateOf<ShopInventory?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.Badge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Staff Workspace",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = "${assignments.size} assigned shop(s) • scoped permissions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pending invitations ready to accept
            if (pendingInvites.isNotEmpty()) {
                item {
                    Text("Pending Staff Invitations", style = MaterialTheme.typography.titleMedium)
                }
                items(pendingInvites, key = { "inv_${it.id}" }) { inv ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(inv.shopName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            PermBadgesRow(inv.canEditInventory, inv.canUpdatePrices, inv.canToggleOpen)
                            Button(
                                enabled = !isBusy,
                                onClick = { onAcceptInvite(inv) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("staff_accept_invite_${inv.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Accept Invitation")
                            }
                        }
                    }
                }
            }

            if (assignments.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No assigned shops yet",
                        subtitle = "When a verified shop owner invites your Google email, you can accept and manage permitted tasks here.",
                        imageRes = null
                    )
                }
            } else {
                item {
                    Text("Assigned Shops", style = MaterialTheme.typography.titleMedium)
                }
                items(assignments, key = { it.id }) { staff ->
                    val shop = assignedShops.firstOrNull { it.id == staff.shopId }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = shop?.name ?: staff.shopName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            PermBadgesRow(staff.canEditInventory, staff.canUpdatePrices, staff.canToggleOpen)
                            if (shop != null && staff.canToggleOpen) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (shop.openNow) "Shop is Open Now" else "Shop is Closed",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Switch(
                                        checked = shop.openNow,
                                        onCheckedChange = { onToggleShopOpen(shop.id, it) },
                                        modifier = Modifier.testTag("staff_toggle_open_${shop.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Permitted Inventory (${staffInventory.size})", style = MaterialTheme.typography.titleMedium)
                }

                if (staffInventory.isEmpty()) {
                    item {
                        Text(
                            "No published products yet in your assigned shop(s).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(staffInventory, key = { it.id }) { item ->
                        val perm = assignmentByShop[item.shopId]
                        val status = AvailabilityStatus.fromRaw(item.availabilityStatus)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                        Text(item.productName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${item.shopName} • Qty: ${item.quantity}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            GeoUtils.formatRelativeTime(item.lastUpdated ?: item.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            GeoUtils.formatPrice(item.price),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        StockStatusBadge(status)
                                    }
                                }

                                // Quick status toggle ONLY if staff has canEditInventory
                                if (perm?.canEditInventory == true) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AvailabilityStatus.entries.forEach { st ->
                                            FilterChip(
                                                selected = status == st,
                                                onClick = {
                                                    if (status != st) {
                                                        onUpdateInventoryFull(item, item.price, item.quantity, st) {}
                                                    }
                                                },
                                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (perm?.canEditInventory == true) {
                                        TextButton(
                                            onClick = { fullEditTarget = item },
                                            modifier = Modifier.testTag("staff_edit_full_${item.id}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit Stock & Price")
                                        }
                                    } else if (perm?.canUpdatePrices == true) {
                                        TextButton(
                                            onClick = { priceOnlyTarget = item },
                                            modifier = Modifier.testTag("staff_edit_price_${item.id}")
                                        ) {
                                            Icon(Icons.Rounded.PriceChange, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Update Price")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fullEditTarget?.let { item ->
        var priceText by remember { mutableStateOf(item.price.toString()) }
        var qtyText by remember { mutableStateOf(item.quantity.toString()) }
        var status by remember { mutableStateOf(AvailabilityStatus.fromRaw(item.availabilityStatus)) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { fullEditTarget = null },
            title = { Text("Update ${item.productName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; err = null },
                        label = { Text("Price (Rs.)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it; err = null },
                        label = { Text("Quantity") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AvailabilityStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    err?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        val p = priceText.toDoubleOrNull()
                        val q = qtyText.toLongOrNull()
                        if (p == null || p < 0.0 || q == null || q < 0L) {
                            err = "Enter valid non-negative numbers"
                        } else {
                            onUpdateInventoryFull(item, p, q, status) { fullEditTarget = null }
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { fullEditTarget = null }) { Text("Cancel") } }
        )
    }

    priceOnlyTarget?.let { item ->
        var priceText by remember { mutableStateOf(item.price.toString()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { priceOnlyTarget = null },
            title = { Text("Update Price") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; err = null },
                        label = { Text("New Price (Rs.)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        val p = priceText.toDoubleOrNull()
                        if (p == null || p < 0.0) {
                            err = "Enter a valid non-negative price"
                        } else {
                            onUpdatePriceOnly(item, p) { priceOnlyTarget = null }
                        }
                    }
                ) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { priceOnlyTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PermBadgesRow(
    canEditInventory: Boolean,
    canUpdatePrices: Boolean,
    canToggleOpen: Boolean
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (canEditInventory) PermChip("Edit Stock")
        if (canUpdatePrices) PermChip("Update Prices")
        if (canToggleOpen) PermChip("Open / Close")
    }
}

@Composable
private fun PermChip(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
