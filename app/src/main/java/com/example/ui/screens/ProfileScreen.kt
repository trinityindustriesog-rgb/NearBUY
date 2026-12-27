package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ApprovalStatus
import com.example.data.ClaimStatus
import com.example.data.FavoriteShop
import com.example.data.GeoLocationState
import com.example.data.OwnershipClaim
import com.example.data.Shop
import com.example.data.ShopInvite
import com.example.data.ShopSuggestion
import com.example.data.SuggestionStatus
import com.example.data.UserProfile
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.ClaimStatusBadge
import com.example.ui.components.SuggestionStatusBadge
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg

@Composable
fun ProfileScreen(
    displayName: String,
    email: String,
    photoUrl: String?,
    profile: UserProfile?,
    isAdmin: Boolean,
    canAccessOwnerDashboard: Boolean,
    canAccessStaffDashboard: Boolean,
    ownerShops: List<Shop>,
    mySuggestions: List<ShopSuggestion>,
    myClaims: List<OwnershipClaim>,
    myStaffInvites: List<ShopInvite>,
    location: GeoLocationState,
    radiusKm: Int,
    favorites: List<FavoriteShop>,
    isBusy: Boolean,
    onOpenShop: (String) -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onOpenStaffDashboard: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onRegisterShopRequest: () -> Unit,
    onSuggestShop: () -> Unit,
    onResubmitSuggestion: (ShopSuggestion) -> Unit,
    onAcceptStaffInvite: (ShopInvite) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingOwnerShops = ownerShops.filter { it.approvalStatus == ApprovalStatus.PENDING.name }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Header Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Profile photo",
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayName.firstOrNull()?.uppercase() ?: "N",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge)
                        Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            color = if (isAdmin) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isAdmin) "SUPER ADMIN" else (profile?.role ?: "CUSTOMER").replace("_", " "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isAdmin) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Pending Staff Invitations (if any)
        if (myStaffInvites.isNotEmpty()) {
            item {
                Text("Staff Invitations (${myStaffInvites.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(myStaffInvites, key = { "invite_${it.id}" }) { inv ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Join ${inv.shopName} as Staff", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val perms = listOfNotNull(
                            "Edit stock".takeIf { inv.canEditInventory },
                            "Prices".takeIf { inv.canUpdatePrices },
                            "Open/Close".takeIf { inv.canToggleOpen }
                        ).joinToString(" • ")
                        Text("Permissions: $perms", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            enabled = !isBusy,
                            onClick = { onAcceptStaffInvite(inv) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_accept_invite_${inv.id}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Accept Invite")
                        }
                    }
                }
            }
        }

        // Preferences Summary
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Active Discovery Area", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${location.label} • $radiusKm km search radius",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Optional Customer Actions: Register Your Shop & Suggest Missing Shop
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Contribute & Business", style = MaterialTheme.typography.titleMedium)

                Surface(
                    onClick = onSuggestShop,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_suggest_shop_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Suggest a Missing Shop", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Help neighbors discover unlisted local shops", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }

                if (!canAccessOwnerDashboard) {
                    Surface(
                        onClick = onRegisterShopRequest,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_register_shop_button")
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
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column {
                                    Text("Register Your Shop", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (pendingOwnerShops.isNotEmpty()) "${pendingOwnerShops.size} request(s) awaiting admin review"
                                        else "Optional — submit your business for verification",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (pendingOwnerShops.isNotEmpty()) {
                                ApprovalStatusBadge(ApprovalStatus.PENDING)
                            } else {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }

        // Pending Shop Verification banner if customer has submitted a shop request
        if (pendingOwnerShops.isNotEmpty() && !canAccessOwnerDashboard) {
            items(pendingOwnerShops, key = { "pending_shop_${it.id}" }) { pShop ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusPendingBg,
                    border = BorderStroke(1.dp, StatusPending.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pShop.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = StatusPending)
                            Text("Pending admin verification • inventory locked", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        ApprovalStatusBadge(ApprovalStatus.PENDING)
                    }
                }
            }
        }

        // Role-Gated Dashboard Shortcuts
        if (canAccessOwnerDashboard || canAccessStaffDashboard || isAdmin) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your Dashboards", style = MaterialTheme.typography.titleMedium)

                    if (canAccessOwnerDashboard) {
                        DashboardLinkRow(
                            icon = Icons.Rounded.Storefront,
                            title = "Shop Owner Dashboard",
                            subtitle = "Manage approved shops, stock, prices & staff",
                            onClick = onOpenOwnerDashboard
                        )
                    }
                    if (canAccessStaffDashboard) {
                        DashboardLinkRow(
                            icon = Icons.Rounded.Badge,
                            title = "Shop Staff Workspace",
                            subtitle = "Update permitted stock, prices & hours",
                            onClick = onOpenStaffDashboard
                        )
                    }
                    if (isAdmin) {
                        DashboardLinkRow(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = "Super Admin Console",
                            subtitle = "Approvals, suggestions, claims, users & audit log",
                            onClick = onOpenAdminDashboard
                        )
                    }
                }
            }
        }

        // My Suggestions
        if (mySuggestions.isNotEmpty()) {
            item {
                Text("My Shop Suggestions (${mySuggestions.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(mySuggestions, key = { "sug_${it.id}" }) { sug ->
                val st = SuggestionStatus.fromRaw(sug.status)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sug.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(sug.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            SuggestionStatusBadge(st)
                        }
                        if (sug.adminNote.isNotBlank()) {
                            Text("Admin note: ${sug.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (st == SuggestionStatus.MORE_INFO_REQUESTED) {
                            TextButton(
                                onClick = { onResubmitSuggestion(sug) },
                                modifier = Modifier.testTag("resubmit_suggestion_${sug.id}")
                            ) {
                                Text("Update & Resubmit")
                            }
                        } else if (st == SuggestionStatus.APPROVED && sug.createdShopId.isNotBlank()) {
                            TextButton(onClick = { onOpenShop(sug.createdShopId) }) {
                                Text("View Unclaimed Listing")
                            }
                        }
                    }
                }
            }
        }

        // My Ownership Claims
        if (myClaims.isNotEmpty()) {
            item {
                Text("My Ownership Claims (${myClaims.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(myClaims, key = { "claim_${it.id}" }) { claim ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(claim.shopName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            ClaimStatusBadge(ClaimStatus.fromRaw(claim.status))
                        }
                        if (claim.adminNote.isNotBlank()) {
                            Text("Admin note: ${claim.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        // Saved Favorites
        item {
            Text("Saved Shops (${favorites.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (favorites.isEmpty()) {
            item {
                Text(
                    "Tap the heart icon on any shop to bookmark it here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(favorites, key = { it.shopId }) { fav ->
                Surface(
                    onClick = { onOpenShop(fav.shopId) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fav.shopName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(fav.categoryName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}

@Composable
private fun DashboardLinkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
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
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
        }
    }
}
