package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.CategoryDisplay
import com.example.data.GeoLocationState
import com.example.data.GeoUtils
import com.example.data.Shop
import com.example.data.ShopSuggestion
import kotlinx.coroutines.launch

@Composable
fun SuggestShopDialog(
    existing: ShopSuggestion? = null,
    categories: List<CategoryDisplay>,
    defaultLocation: GeoLocationState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        category: CategoryDisplay,
        address: String,
        phone: String,
        notes: String,
        lat: Double,
        lng: Double
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var selectedCat by remember {
        mutableStateOf(
            categories.firstOrNull { it.id == existing?.categoryId } ?: categories.first()
        )
    }
    var catMenuOpen by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var latText by remember { mutableStateOf((existing?.latitude ?: defaultLocation.latitude).toString()) }
    var lngText by remember { mutableStateOf((existing?.longitude ?: defaultLocation.longitude).toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val gpsLauncher = rememberLauncherForActivityResult(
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
        title = {
            Text(
                if (existing == null) "Suggest a Missing Shop" else "Update & Resubmit",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (existing?.adminNote?.isNotBlank() == true) {
                    Text(
                        text = "Admin requested: ${existing.adminNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Approved community suggestions appear as public unclaimed listings. You will not automatically receive ownership.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Shop Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suggest_shop_name_input")
                )

                Box {
                    OutlinedButton(
                        onClick = { catMenuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Category: ${selectedCat.name}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = catMenuOpen, onDismissRequest = { catMenuOpen = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCat = cat
                                    catMenuOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; errorMsg = null },
                    label = { Text("Street Address / Landmark *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suggest_shop_address_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it; errorMsg = null },
                        label = { Text("Latitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it; errorMsg = null },
                        label = { Text("Longitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedButton(
                    onClick = {
                        gpsLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use Current GPS")
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("Helpful details (hours, landmarks)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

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
                        errorMsg = "Enter a valid shop name."
                    } else if (address.trim().length < 3) {
                        errorMsg = "Enter a valid address or landmark."
                    } else if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
                        errorMsg = "Enter valid GPS coordinates."
                    } else {
                        onSubmit(name, selectedCat, address, phone, notes, lat, lng)
                    }
                },
                modifier = Modifier.testTag("submit_suggestion_button")
            ) {
                Text(if (existing == null) "Submit Suggestion" else "Resubmit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ClaimShopDialog(
    shop: Shop,
    defaultEmail: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        businessRole: String,
        verificationPhone: String,
        verificationEmail: String,
        evidenceNotes: String,
        evidencePhotoUri: String
    ) -> Unit
) {
    var businessRole by remember { mutableStateOf("") }
    var verificationPhone by remember { mutableStateOf("") }
    var verificationEmail by remember { mutableStateOf(defaultEmail) }
    var evidenceNotes by remember { mutableStateOf("") }
    var evidencePhotoUri by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) evidencePhotoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Claim ${shop.name}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Only verified business owners can manage listings. Super Admin will review your proof before transferring ownership.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = businessRole,
                    onValueChange = { businessRole = it; errorMsg = null },
                    label = { Text("Your Role * (e.g. Owner, Director)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_role_input")
                )
                OutlinedTextField(
                    value = verificationPhone,
                    onValueChange = { verificationPhone = it; errorMsg = null },
                    label = { Text("Business Phone Number *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_phone_input")
                )
                OutlinedTextField(
                    value = verificationEmail,
                    onValueChange = { verificationEmail = it },
                    label = { Text("Verification Email (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = evidenceNotes,
                    onValueChange = { evidenceNotes = it.take(600); errorMsg = null },
                    label = { Text("Proof of Ownership *") },
                    placeholder = { Text("Registration ID, storefront details, or utility bill info") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_evidence_input")
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (evidencePhotoUri.isBlank()) "Attach Verification Photo (optional)"
                        else "Evidence Photo Attached ✓"
                    )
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
                    if (businessRole.trim().length < 2) {
                        errorMsg = "Enter your role in this business."
                    } else if (verificationPhone.trim().length < 5) {
                        errorMsg = "Enter a valid phone number."
                    } else if (evidenceNotes.trim().length < 5) {
                        errorMsg = "Please provide brief proof of ownership."
                    } else {
                        onSubmit(businessRole, verificationPhone, verificationEmail, evidenceNotes, evidencePhotoUri)
                    }
                },
                modifier = Modifier.testTag("submit_claim_button")
            ) {
                Text("Submit Claim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun InviteStaffDialog(
    approvedShops: List<Shop>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onInvite: (
        shop: Shop,
        staffEmail: String,
        canEditInventory: Boolean,
        canUpdatePrices: Boolean,
        canToggleOpen: Boolean
    ) -> Unit
) {
    var selectedShop by remember { mutableStateOf(approvedShops.first()) }
    var shopMenu by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var canEditInventory by remember { mutableStateOf(true) }
    var canUpdatePrices by remember { mutableStateOf(true) }
    var canToggleOpen by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invite Shop Staff", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (approvedShops.size > 1) {
                    Box {
                        OutlinedButton(
                            onClick = { shopMenu = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Shop: ${selectedShop.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = shopMenu, onDismissRequest = { shopMenu = false }) {
                            approvedShops.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.name) },
                                    onClick = {
                                        selectedShop = s
                                        shopMenu = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Inviting staff for ${selectedShop.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = { Text("Staff Google Email *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_staff_email_input")
                )

                Text(
                    "Granted Permissions:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                PermissionSwitchRow("Edit stock & availability", canEditInventory) {
                    canEditInventory = it
                    if (it) canUpdatePrices = true
                }
                PermissionSwitchRow("Update product prices", canUpdatePrices) {
                    canUpdatePrices = it
                }
                PermissionSwitchRow("Toggle Open / Closed status", canToggleOpen) {
                    canToggleOpen = it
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
                    val clean = email.trim()
                    if (!clean.contains("@") || clean.length < 5) {
                        errorMsg = "Enter a valid Google email address."
                    } else if (!canEditInventory && !canUpdatePrices && !canToggleOpen) {
                        errorMsg = "Grant at least one permission."
                    } else {
                        onInvite(selectedShop, clean, canEditInventory, canUpdatePrices, canToggleOpen)
                    }
                },
                modifier = Modifier.testTag("send_staff_invite_button")
            ) {
                Text("Send Invite")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PermissionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
