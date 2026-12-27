package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ApprovalStatus
import com.example.data.AvailabilityStatus
import com.example.data.CategoryDisplay
import com.example.data.GeoLocationState
import com.example.data.GeoUtils
import com.example.data.InventoryHistory
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.SearchLog
import com.example.data.Shop
import com.example.data.ShopInventory
import com.example.data.ShopInvite
import com.example.data.ShopStaff
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InviteStaffDialog
import com.example.ui.components.StockStatusBadge
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import kotlinx.coroutines.launch

@Composable
fun OwnerDashboardScreen(
    ownerShops: List<Shop>,
    ownerInventory: List<ShopInventory>,
    inventoryHistory: List<InventoryHistory>,
    searchLogs: List<SearchLog>,
    ownerInvites: List<ShopInvite>,
    ownerStaff: List<ShopStaff>,
    categories: List<CategoryDisplay>,
    productCategories: List<ProductCategory>,
    catalogProducts: List<Product>,
    currentLocation: GeoLocationState,
    isBusy: Boolean,
    onRegisterShop: (
        name: String,
        category: CategoryDisplay,
        address: String,
        phone: String,
        email: String,
        description: String,
        lat: Double,
        lng: Double,
        hours: String,
        logoUri: String,
        coverUri: String,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateShop: (
        shop: Shop,
        name: String,
        category: CategoryDisplay,
        address: String,
        phone: String,
        email: String,
        description: String,
        lat: Double,
        lng: Double,
        hours: String,
        openNow: Boolean,
        logoUri: String,
        coverUri: String,
        onDone: () -> Unit
    ) -> Unit,
    onToggleShopOpen: (Shop, Boolean) -> Unit,
    onDeleteShop: (Shop) -> Unit,
    onAddInventory: (
        shop: Shop,
        existingProduct: Product?,
        name: String,
        brand: String,
        category: String,
        unit: String,
        aliasesCsv: String,
        price: Double,
        quantity: Long,
        status: AvailabilityStatus,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateInventory: (ShopInventory, Double, Long, AvailabilityStatus, () -> Unit) -> Unit,
    onDeleteInventory: (ShopInventory) -> Unit,
    onInviteStaff: (Shop, String, Boolean, Boolean, Boolean, () -> Unit) -> Unit,
    onUpdateStaffPermissions: (ShopStaff, Boolean, Boolean, Boolean, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showShopForm by remember { mutableStateOf(false) }
    var editingShop by remember { mutableStateOf<Shop?>(null) }
    var addProductTargetShop by remember { mutableStateOf<Shop?>(null) }
    var editingInventory by remember { mutableStateOf<ShopInventory?>(null) }
    var showInviteDialog by remember { mutableStateOf(false) }

    val approvedShops = remember(ownerShops) {
        ownerShops.filter { it.approvalStatus == ApprovalStatus.APPROVED.name }
    }
    val tabs = listOf("Shops", "Inventory", "Staff", "Searches", "History")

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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Shop Dashboard",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${ownerShops.size} shop(s) • ${ownerInventory.size} inventory items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingShop = null
                        showShopForm = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("register_shop_button")
                ) {
                    Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Register")
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (ownerShops.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "Register your first business",
                                subtitle = "Add your shop address, GPS coordinates, opening hours, and products so nearby customers can find your stock in real time.",
                                primaryActionLabel = "Register Your Shop",
                                onPrimaryAction = {
                                    editingShop = null
                                    showShopForm = true
                                }
                            )
                        }
                    } else {
                        items(ownerShops, key = { it.id }) { shop ->
                            val status = ApprovalStatus.fromRaw(shop.approvalStatus)
                            val shopItemCount = ownerInventory.count { it.shopId == shop.id }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(shop.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${shop.categoryName} • $shopItemCount products",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                shop.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        ApprovalStatusBadge(status)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                if (shop.openNow) "Open Now" else "Closed",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Switch(
                                                checked = shop.openNow,
                                                onCheckedChange = { onToggleShopOpen(shop, it) }
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                editingShop = shop
                                                showShopForm = true
                                            }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${shop.name}")
                                            }
                                            IconButton(onClick = { onDeleteShop(shop) }) {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    contentDescription = "Delete ${shop.name}",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }

                                    val isApproved = status == ApprovalStatus.APPROVED
                                    if (!isApproved) {
                                        Surface(
                                            color = StatusPendingBg,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (status == ApprovalStatus.PENDING) {
                                                    "Pending admin verification — inventory publishing is locked until approved."
                                                } else {
                                                    "Shop rejected — edit details to resubmit for review."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StatusPending,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    Button(
                                        enabled = isApproved,
                                        onClick = { addProductTargetShop = shop },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("add_product_to_${shop.id}"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (isApproved) "Add Product to Inventory"
                                            else "Inventory Locked Until Approved"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (approvedShops.isNotEmpty()) {
                        item {
                            OutlinedButton(
                                onClick = { addProductTargetShop = approvedShops.first() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Product to ${approvedShops.first().name}")
                            }
                        }
                    } else if (ownerShops.isNotEmpty()) {
                        item {
                            Surface(
                                color = StatusPendingBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Your shop is awaiting admin verification. You can publish products once approved.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusPending,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    if (ownerInventory.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No products added yet",
                                subtitle = "Add items with live prices and stock counts so customers searching nearby see your store.",
                                imageRes = null
                            )
                        }
                    } else {
                        items(ownerInventory, key = { it.id }) { item ->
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

                                    // Quick Stock Status Toggle Chips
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
                                                        onUpdateInventory(item, item.price, item.quantity, st) {}
                                                    }
                                                },
                                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = { editingInventory = item }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit Price / Qty")
                                        }
                                        TextButton(onClick = { onDeleteInventory(item) }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Remove", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                // Shop Staff Management Tab
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            enabled = approvedShops.isNotEmpty() && !isBusy,
                            onClick = { showInviteDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_invite_staff_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (approvedShops.isNotEmpty()) "Invite Staff Member"
                                else "Approve a Shop to Invite Staff"
                            )
                        }
                    }
                    item {
                        Text("Active & Revoked Staff (${ownerStaff.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (ownerStaff.isEmpty()) {
                        item {
                            Text(
                                "No staff members have accepted an invite yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(ownerStaff, key = { it.id }) { staff ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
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
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(staff.staffName.ifBlank { staff.staffEmail }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${staff.staffEmail} • ${staff.shopName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = staff.active,
                                            onCheckedChange = {
                                                onUpdateStaffPermissions(
                                                    staff,
                                                    staff.canEditInventory,
                                                    staff.canUpdatePrices,
                                                    staff.canToggleOpen,
                                                    it
                                                )
                                            }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = staff.canEditInventory,
                                            onClick = {
                                                val next = !staff.canEditInventory
                                                onUpdateStaffPermissions(
                                                    staff, next, if (next) true else staff.canUpdatePrices, staff.canToggleOpen, staff.active
                                                )
                                            },
                                            label = { Text("Edit Stock", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        FilterChip(
                                            selected = staff.canUpdatePrices,
                                            onClick = {
                                                onUpdateStaffPermissions(
                                                    staff, staff.canEditInventory, !staff.canUpdatePrices, staff.canToggleOpen, staff.active
                                                )
                                            },
                                            label = { Text("Prices", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        FilterChip(
                                            selected = staff.canToggleOpen,
                                            onClick = {
                                                onUpdateStaffPermissions(
                                                    staff, staff.canEditInventory, staff.canUpdatePrices, !staff.canToggleOpen, staff.active
                                                )
                                            },
                                            label = { Text("Open/Close", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Sent Invitations (${ownerInvites.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(ownerInvites, key = { "sent_${it.id}" }) { inv ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.staffEmail, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(inv.shopName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(inv.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            3 -> {
                // Customer Product Search Demand Insights
                val grouped = remember(searchLogs) {
                    searchLogs.groupBy { it.normalizedQuery.ifBlank { it.queryText.lowercase() } }
                        .map { (_, entries) ->
                            Triple(entries.first().queryText, entries.size, entries.map { it.resultCount }.average())
                        }
                        .sortedByDescending { it.second }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "What local shoppers are searching for",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (grouped.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No customer searches yet",
                                subtitle = "As shoppers search for products nearby, popular anonymized demand signals appear here.",
                                imageRes = null
                            )
                        }
                    } else {
                        items(grouped, key = { it.first }) { (term, count, avgResults) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.TrendingUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(term, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "Avg ${avgResults.toInt()} results shown",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            "$count searches",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            4 -> {
                // Inventory Audit History
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (inventoryHistory.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No inventory history yet",
                                subtitle = "Price and stock updates are automatically logged here.",
                                imageRes = null
                            )
                        }
                    } else {
                        items(inventoryHistory, key = { it.id }) { h ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(h.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${GeoUtils.formatPrice(h.previousPrice)} → ${GeoUtils.formatPrice(h.newPrice)} • Qty ${h.previousQuantity} → ${h.newQuantity}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${AvailabilityStatus.fromRaw(h.previousStatus).label} → ${AvailabilityStatus.fromRaw(h.newStatus).label} • ${GeoUtils.formatRelativeTime(h.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (showShopForm) {
        ShopRegistrationDialog(
            existing = editingShop,
            categories = categories,
            defaultLocation = currentLocation,
            isBusy = isBusy,
            onDismiss = { showShopForm = false },
            onSave = { name, cat, addr, phone, email, desc, lat, lng, hours, logo, cover ->
                val target = editingShop
                if (target == null) {
                    onRegisterShop(name, cat, addr, phone, email, desc, lat, lng, hours, logo, cover) {
                        showShopForm = false
                    }
                } else {
                    onUpdateShop(target, name, cat, addr, phone, email, desc, lat, lng, hours, target.openNow, logo, cover) {
                        showShopForm = false
                    }
                }
            }
        )
    }

    addProductTargetShop?.let { targetShop ->
        AddInventoryDialog(
            shop = targetShop,
            ownerShops = ownerShops,
            catalogProducts = catalogProducts,
            productCategories = productCategories,
            isBusy = isBusy,
            onDismiss = { addProductTargetShop = null },
            onSave = { selectedShop, existingProd, name, brand, cat, unit, aliases, price, qty, status ->
                onAddInventory(selectedShop, existingProd, name, brand, cat, unit, aliases, price, qty, status) {
                    addProductTargetShop = null
                }
            }
        )
    }

    editingInventory?.let { inv ->
        EditInventoryDialog(
            item = inv,
            isBusy = isBusy,
            onDismiss = { editingInventory = null },
            onSave = { price, qty, status ->
                onUpdateInventory(inv, price, qty, status) {
                    editingInventory = null
                }
            }
        )
    }

    if (showInviteDialog && approvedShops.isNotEmpty()) {
        InviteStaffDialog(
            approvedShops = approvedShops,
            isBusy = isBusy,
            onDismiss = { showInviteDialog = false },
            onInvite = { shop, email, editInv, updPrice, toggleOpen ->
                onInviteStaff(shop, email, editInv, updPrice, toggleOpen) {
                    showInviteDialog = false
                }
            }
        )
    }
}

@Composable
private fun ShopRegistrationDialog(
    existing: Shop?,
    categories: List<CategoryDisplay>,
    defaultLocation: GeoLocationState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, CategoryDisplay, String, String, String, String, Double, Double, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var selectedCat by remember {
        mutableStateOf(categories.firstOrNull { it.id == existing?.categoryId } ?: categories.first())
    }
    var catMenuOpen by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var email by remember { mutableStateOf(existing?.contactEmail ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var latText by remember { mutableStateOf((existing?.latitude ?: defaultLocation.latitude).toString()) }
    var lngText by remember { mutableStateOf((existing?.longitude ?: defaultLocation.longitude).toString()) }
    var hours by remember { mutableStateOf(existing?.openingHours ?: "08:30 - 21:00") }
    var logoUri by remember { mutableStateOf(existing?.logoUri ?: "") }
    var coverUri by remember { mutableStateOf(existing?.coverPhotoUri ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logoUri = uri.toString()
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri.toString()
    }
    val gpsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            scope.launch {
                val gps = GeoUtils.fetchCurrentGpsLocation(context)
                if (gps != null) {
                    latText = gps.latitude.toString()
                    lngText = gps.longitude.toString()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Register Business" else "Edit Shop") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Shop Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shop_name_input")
                )

                Box {
                    OutlinedButton(
                        onClick = { catMenuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Category: ${selectedCat.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = catMenuOpen, onDismissRequest = { catMenuOpen = false }) {
                        categories.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name) },
                                onClick = { selectedCat = c; catMenuOpen = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; errorMsg = null },
                    label = { Text("Street Address *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shop_address_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedButton(
                    onClick = {
                        gpsPermLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use Current GPS Coordinates")
                }

                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it },
                    label = { Text("Opening Hours") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Business Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Short Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (logoUri.isBlank()) "Logo" else "Logo ✓", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (coverUri.isBlank()) "Cover Photo" else "Cover ✓", style = MaterialTheme.typography.labelSmall)
                    }
                }

                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lng = lngText.toDoubleOrNull()
                    if (name.trim().length < 2) {
                        errorMsg = "Enter a shop name (min 2 chars)"
                    } else if (address.trim().length < 3) {
                        errorMsg = "Enter a valid address"
                    } else if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
                        errorMsg = "Enter valid GPS coordinates"
                    } else {
                        onSave(name, selectedCat, address, phone, email, description, lat, lng, hours, logoUri, coverUri)
                    }
                },
                modifier = Modifier.testTag("save_shop_button")
            ) {
                Text(if (existing == null) "Submit Shop" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddInventoryDialog(
    shop: Shop,
    ownerShops: List<Shop>,
    catalogProducts: List<Product>,
    productCategories: List<ProductCategory>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Shop, Product?, String, String, String, String, String, Double, Long, AvailabilityStatus) -> Unit
) {
    var selectedShop by remember { mutableStateOf(shop) }
    var shopMenu by remember { mutableStateOf(false) }
    var pickedProduct by remember { mutableStateOf<Product?>(null) }
    var productName by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(productCategories.firstOrNull()?.name ?: "Beverages") }
    var unit by remember { mutableStateOf("") }
    var aliases by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("10") }
    var status by remember { mutableStateOf(AvailabilityStatus.IN_STOCK) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Inventory Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ownerShops.size > 1) {
                    Box {
                        OutlinedButton(onClick = { shopMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Shop: ${selectedShop.name}")
                        }
                        DropdownMenu(expanded = shopMenu, onDismissRequest = { shopMenu = false }) {
                            ownerShops.forEach { s ->
                                DropdownMenuItem(text = { Text(s.name) }, onClick = { selectedShop = s; shopMenu = false })
                            }
                        }
                    }
                }

                if (catalogProducts.isNotEmpty() && pickedProduct == null) {
                    Text(
                        "Quick pick from catalog:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        catalogProducts.take(8).forEach { prod ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    pickedProduct = prod
                                    productName = prod.name
                                    brand = prod.brand
                                    category = prod.categoryName
                                    unit = prod.unit
                                },
                                label = { Text(prod.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                if (pickedProduct != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Linked: ${pickedProduct!!.name}", style = MaterialTheme.typography.labelMedium)
                            TextButton(onClick = { pickedProduct = null }) { Text("New") }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = productName,
                        onValueChange = { productName = it; errorMsg = null },
                        label = { Text("Product Name * (e.g. Coca-Cola 1L)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("inv_product_name_input")
                    )
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("Category") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit (1L, 500g)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = aliases,
                        onValueChange = { aliases = it },
                        label = { Text("Alt spellings (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; errorMsg = null },
                        label = { Text("Price (Rs.) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("inv_price_input")
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Quantity *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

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

                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val price = priceText.toDoubleOrNull()
                    val qty = qtyText.toLongOrNull()
                    if (pickedProduct == null && productName.trim().length < 2) {
                        errorMsg = "Enter a product name"
                    } else if (price == null || price < 0.0) {
                        errorMsg = "Enter a valid price"
                    } else if (qty == null || qty < 0L) {
                        errorMsg = "Enter a valid quantity"
                    } else {
                        onSave(selectedShop, pickedProduct, productName, brand, category, unit, aliases, price, qty, status)
                    }
                },
                modifier = Modifier.testTag("save_inventory_button")
            ) {
                Text("Add Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditInventoryDialog(
    item: ShopInventory,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double, Long, AvailabilityStatus) -> Unit
) {
    var priceText by remember { mutableStateOf(item.price.toString()) }
    var qtyText by remember { mutableStateOf(item.quantity.toString()) }
    var status by remember { mutableStateOf(AvailabilityStatus.fromRaw(item.availabilityStatus)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update ${item.productName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; errorMsg = null },
                    label = { Text("Price (Rs.)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; errorMsg = null },
                    label = { Text("Stock Quantity") },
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
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val price = priceText.toDoubleOrNull()
                    val qty = qtyText.toLongOrNull()
                    if (price == null || price < 0.0 || qty == null || qty < 0L) {
                        errorMsg = "Enter valid non-negative values"
                    } else {
                        onSave(price, qty, status)
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
