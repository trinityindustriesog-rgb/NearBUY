package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ApprovalStatus
import com.example.data.AuditLog
import com.example.data.AvailabilityStatus
import com.example.data.ClaimStatus
import com.example.data.GeoUtils
import com.example.data.InventoryHistory
import com.example.data.OwnershipClaim
import com.example.data.OwnershipStatus
import com.example.data.ProductCategory
import com.example.data.Shop
import com.example.data.ShopCategory
import com.example.data.ShopInventory
import com.example.data.ShopSuggestion
import com.example.data.SuggestionStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.ClaimStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SuggestionStatusBadge
import com.example.ui.theme.StatusInStock
import com.example.ui.theme.StatusOutOfStock
import com.example.ui.theme.StatusPending

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    allShops: List<Shop>,
    allUsers: List<UserProfile>,
    allInventory: List<ShopInventory>,
    allHistory: List<InventoryHistory>,
    shopCategories: List<ShopCategory>,
    productCategories: List<ProductCategory>,
    allSuggestions: List<ShopSuggestion>,
    allClaims: List<OwnershipClaim>,
    auditLogs: List<AuditLog>,
    isBusy: Boolean,
    onApproveShop: (String, ApprovalStatus) -> Unit,
    onAddShopCategory: (String, String, Int, () -> Unit) -> Unit,
    onToggleShopCategory: (String, Boolean) -> Unit,
    onAddProductCategory: (String, String, () -> Unit) -> Unit,
    onToggleProductCategory: (String, Boolean) -> Unit,
    onUpdateUser: (String, UserRole, Boolean) -> Unit,
    onModerateSuggestion: (ShopSuggestion, SuggestionStatus, String, () -> Unit) -> Unit,
    onDecideClaim: (OwnershipClaim, Boolean, String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isAdmin) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateView(
                title = "Super Admin Access Only",
                subtitle = "Sign in with a verified platform administrator account to manage shop approvals, categories, user accounts, and live analytics.",
                imageRes = null
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddShopCat by remember { mutableStateOf(false) }
    var showAddProdCat by remember { mutableStateOf(false) }
    var moderateTarget by remember { mutableStateOf<Pair<ShopSuggestion, SuggestionStatus>?>(null) }
    var claimNoteTarget by remember { mutableStateOf<Pair<OwnershipClaim, Boolean>?>(null) }

    val tabs = listOf("Overview", "Shops", "Suggestions", "Claims", "Categories", "Users", "Audit Log")
    val pendingCount = remember(allShops) { allShops.count { it.approvalStatus == ApprovalStatus.PENDING.name } }
    val pendingSuggestions = remember(allSuggestions) {
        allSuggestions.count { it.status == SuggestionStatus.PENDING.name }
    }
    val pendingClaims = remember(allClaims) {
        allClaims.count { it.status == ClaimStatus.PENDING.name }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Super Admin",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val badge = when (idx) {
                        1 -> pendingCount
                        2 -> pendingSuggestions
                        3 -> pendingClaims
                        else -> 0
                    }
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = {
                            Text(
                                text = if (badge > 0) "$label ($badge)" else label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard("Pending Shops", "$pendingCount", Icons.Rounded.PendingActions, StatusPending, Modifier.weight(1f))
                            KpiCard("Suggestions", "$pendingSuggestions", Icons.Rounded.Storefront, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard("Pending Claims", "$pendingClaims", Icons.Rounded.AdminPanelSettings, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                            KpiCard("Users / Stock", "${allUsers.size} / ${allInventory.size}", Icons.Rounded.People, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                        }
                    }
                    item {
                        Text("Pending Shop Approvals", style = MaterialTheme.typography.titleLarge)
                    }
                    val pendingShops = allShops.filter { it.approvalStatus == ApprovalStatus.PENDING.name }
                    if (pendingShops.isEmpty()) {
                        item {
                            Text(
                                "All shop registrations are reviewed.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(pendingShops, key = { it.id }) { shop ->
                            AdminShopCard(shop, isBusy, onApproveShop)
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (allShops.isEmpty()) {
                        item {
                            EmptyStateView("No registered shops", "Shops registered by owners appear here for approval.", imageRes = null)
                        }
                    } else {
                        items(allShops, key = { it.id }) { shop ->
                            AdminShopCard(shop, isBusy, onApproveShop)
                        }
                    }
                }
            }
            2 -> {
                // Community Shop Suggestions Queue
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (allSuggestions.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No shop suggestions",
                                subtitle = "Customer suggestions appear here. Approved suggestions become public unclaimed listings.",
                                imageRes = null
                            )
                        }
                    } else {
                        items(allSuggestions, key = { it.id }) { sug ->
                            val st = SuggestionStatus.fromRaw(sug.status)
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
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sug.name, style = MaterialTheme.typography.titleMedium)
                                            Text("${sug.categoryName} • ${sug.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Suggested by ${sug.submittedByName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        SuggestionStatusBadge(st)
                                    }
                                    if (sug.notes.isNotBlank()) {
                                        Text(sug.notes, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (sug.adminNote.isNotBlank()) {
                                        Text("Admin note: ${sug.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    if (st != SuggestionStatus.APPROVED && st != SuggestionStatus.REJECTED) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(
                                                enabled = !isBusy,
                                                onClick = { onModerateSuggestion(sug, SuggestionStatus.APPROVED, "Published as unclaimed listing") {} },
                                                colors = ButtonDefaults.buttonColors(containerColor = StatusInStock),
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(10.dp)
                                            ) { Text("Approve", style = MaterialTheme.typography.labelSmall) }
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = { moderateTarget = sug to SuggestionStatus.MORE_INFO_REQUESTED },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(10.dp)
                                            ) { Text("Need Info", style = MaterialTheme.typography.labelSmall) }
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = { moderateTarget = sug to SuggestionStatus.REJECTED },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(10.dp)
                                            ) { Text("Reject", color = StatusOutOfStock, style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                // Shop Ownership Claims Queue
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (allClaims.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No ownership claims",
                                subtitle = "Claims submitted on unclaimed shop listings appear here for verification.",
                                imageRes = null
                            )
                        }
                    } else {
                        items(allClaims, key = { it.id }) { claim ->
                            val st = ClaimStatus.fromRaw(claim.status)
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
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(claim.shopName, style = MaterialTheme.typography.titleMedium)
                                            Text("${claim.claimantName} (${claim.businessRole})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            Text("Phone: ${claim.verificationPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (claim.verificationEmail.isNotBlank()) {
                                                Text("Email: ${claim.verificationEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        ClaimStatusBadge(st)
                                    }
                                    Text("Proof: ${claim.evidenceNotes}", style = MaterialTheme.typography.bodySmall)
                                    if (claim.evidencePhotoUri.isNotBlank()) {
                                        Text("Evidence photo attached", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (claim.adminNote.isNotBlank()) {
                                        Text("Note: ${claim.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    if (st == ClaimStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                enabled = !isBusy,
                                                onClick = { onDecideClaim(claim, true, "Ownership verified by admin") {} },
                                                colors = ButtonDefaults.buttonColors(containerColor = StatusInStock),
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) { Text("Approve Owner") }
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = { claimNoteTarget = claim to false },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) { Text("Reject", color = StatusOutOfStock) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            4 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Custom Shop Categories", style = MaterialTheme.typography.titleLarge)
                            Button(onClick = { showAddShopCat = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }
                    items(shopCategories, key = { "sc_${it.id}" }) { cat ->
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
                                Column {
                                    Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Icon: ${cat.iconKey} • Order: ${cat.sortOrder}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = cat.active, onCheckedChange = { onToggleShopCategory(cat.id, it) })
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Product Categories", style = MaterialTheme.typography.titleLarge)
                            Button(onClick = { showAddProdCat = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }
                    items(productCategories, key = { "pc_${it.id}" }) { pcat ->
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
                                    Text(pcat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (pcat.description.isNotBlank()) {
                                        Text(pcat.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(checked = pcat.active, onCheckedChange = { onToggleProductCategory(pcat.id, it) })
                            }
                        }
                    }
                }
            }
            5 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(allUsers, key = { it.id }) { u ->
                        val role = UserRole.fromRaw(u.role)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(if (u.suspended) "Suspended" else "Active", style = MaterialTheme.typography.labelSmall)
                                        Switch(
                                            checked = !u.suspended,
                                            onCheckedChange = { onUpdateUser(u.userId.ifBlank { u.id }, role, !it) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    UserRole.entries.forEach { r ->
                                        FilterChip(
                                            selected = role == r,
                                            onClick = { onUpdateUser(u.userId.ifBlank { u.id }, r, u.suspended) },
                                            label = { Text(r.name.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            6 -> {
                // Immutable Audit Log + Inventory Activity
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Administrative Audit Trail", style = MaterialTheme.typography.titleMedium)
                    }
                    if (auditLogs.isEmpty()) {
                        item {
                            Text(
                                "No administrative actions recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(auditLogs, key = { "audit_${it.id}" }) { log ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(log.action.replace("_", " "), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${log.actorEmail} • ${GeoUtils.formatRelativeTime(log.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Text("Recent Inventory Updates", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(allHistory.take(30), key = { it.id }) { h ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(h.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${GeoUtils.formatPrice(h.previousPrice)} → ${GeoUtils.formatPrice(h.newPrice)} • ${AvailabilityStatus.fromRaw(h.newStatus).label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    GeoUtils.formatRelativeTime(h.createdAt),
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

    if (showAddShopCat) {
        var name by remember { mutableStateOf("") }
        var iconKey by remember { mutableStateOf("store") }
        val icons = listOf("store", "restaurant", "grocery", "clothing", "pharmacy", "hardware", "electronics", "bakery", "bookshop", "beauty", "auto", "furniture")
        AlertDialog(
            onDismissRequest = { showAddShopCat = false },
            title = { Text("Add Shop Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        icons.forEach { k ->
                            FilterChip(selected = iconKey == k, onClick = { iconKey = k }, label = { Text(k) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().length >= 2 && !isBusy,
                    onClick = { onAddShopCategory(name, iconKey, 20 + shopCategories.size) { showAddShopCat = false } }
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddShopCat = false }) { Text("Cancel") } }
        )
    }

    if (showAddProdCat) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddProdCat = false },
            title = { Text("Add Product Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") })
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().length >= 2 && !isBusy,
                    onClick = { onAddProductCategory(name, desc) { showAddProdCat = false } }
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddProdCat = false }) { Text("Cancel") } }
        )
    }

    moderateTarget?.let { (sug, targetStatus) ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { moderateTarget = null },
            title = { Text(if (targetStatus == SuggestionStatus.MORE_INFO_REQUESTED) "Request More Info" else "Reject Suggestion") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(500) },
                    label = { Text("Note for customer") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onModerateSuggestion(sug, targetStatus, note.ifBlank { targetStatus.label }) {
                            moderateTarget = null
                        }
                    }
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { moderateTarget = null }) { Text("Cancel") } }
        )
    }

    claimNoteTarget?.let { (claim, approve) ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { claimNoteTarget = null },
            title = { Text(if (approve) "Approve Ownership" else "Reject Ownership Claim") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(500) },
                    label = { Text("Reason / Note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onDecideClaim(claim, approve, note.ifBlank { "Rejected by admin" }) {
                            claimNoteTarget = null
                        }
                    }
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { claimNoteTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun KpiCard(title: String, value: String, icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminShopCard(
    shop: Shop,
    isBusy: Boolean,
    onApproveShop: (String, ApprovalStatus) -> Unit
) {
    val status = ApprovalStatus.fromRaw(shop.approvalStatus)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(shop.name, style = MaterialTheme.typography.titleMedium)
                    Text("${shop.categoryName} • ${shop.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ApprovalStatusBadge(status)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status != ApprovalStatus.APPROVED) {
                    Button(
                        enabled = !isBusy,
                        onClick = { onApproveShop(shop.id, ApprovalStatus.APPROVED) },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusInStock),
                        modifier = Modifier.weight(1f).testTag("approve_shop_${shop.id}"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve")
                    }
                }
                if (status != ApprovalStatus.REJECTED) {
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = { onApproveShop(shop.id, ApprovalStatus.REJECTED) },
                        modifier = Modifier.weight(1f).testTag("reject_shop_${shop.id}"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = StatusOutOfStock, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", color = StatusOutOfStock)
                    }
                }
            }
        }
    }
}
