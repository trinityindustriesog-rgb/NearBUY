package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AvailabilityStatus
import com.example.data.BUILT_IN_SHOP_CATEGORIES
import com.example.data.GeoLocationState
import com.example.data.GeoUtils
import com.example.data.NearbuyRepository
import com.example.data.ProductSortOption
import com.example.data.RbacRepository
import com.example.data.Review
import com.example.data.Shop
import com.example.data.ShopInventory
import com.example.data.ShopSuggestion
import com.example.data.UiState
import com.example.data.attemptAutoSignIn
import com.example.data.signOut
import kotlinx.coroutines.launch
import com.example.ui.components.SuggestShopDialog
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ShopDetailScreen
import com.example.ui.screens.StaffDashboardScreen
import com.example.viewmodel.NearbuyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class NearbuyTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DISCOVER("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    SEARCH("Search", Icons.Rounded.Search, Icons.Outlined.Search),
    MY_SHOP("My Shop", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    STAFF("Staff", Icons.Rounded.Badge, Icons.Outlined.Badge),
    ADMIN("Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showSignInScreen by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                showSignInScreen = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    showSignInScreen = false
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedNearbuyShell(
                    firebaseUser = user,
                    onSignedOut = { currentUser = null }
                )
            }
        }
        showSignInScreen -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    showSignInScreen = false
                },
                onDismiss = { showSignInScreen = false }
            )
        }
        else -> {
            GuestNearbuyShell(
                onRequestSignIn = { showSignInScreen = true }
            )
        }
    }
}

@Composable
private fun GuestNearbuyShell(
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(NearbuyTab.DISCOVER) }
    var location by remember { mutableStateOf(GeoLocationState()) }
    var radiusKm by remember { mutableIntStateOf(5) }
    var isLocating by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var showMapView by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var availFilter by remember { mutableStateOf<AvailabilityStatus?>(null) }
    var maxPriceFilter by remember { mutableStateOf<Double?>(null) }
    var sortOption by remember { mutableStateOf(ProductSortOption.NEAREST) }
    val snackbarHostState = remember { SnackbarHostState() }

    val guestTabs = remember { listOf(NearbuyTab.DISCOVER, NearbuyTab.SEARCH, NearbuyTab.PROFILE) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        guestTabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab == NearbuyTab.PROFILE) onRequestSignIn()
                                    else currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = if (tab == NearbuyTab.PROFILE) "Sign in" else tab.label
                                    )
                                },
                                label = {
                                    Text(if (tab == NearbuyTab.PROFILE) "Sign In" else tab.label, maxLines = 1)
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.statusBarsPadding()) {
                        guestTabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == NearbuyTab.PROFILE) onRequestSignIn()
                                    else currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = if (tab == NearbuyTab.PROFILE) "Sign in" else tab.label
                                    )
                                },
                                label = {
                                    Text(if (tab == NearbuyTab.PROFILE) "Sign In" else tab.label, maxLines = 1)
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        NearbuyTab.SEARCH -> SearchScreen(
                            query = searchQuery,
                            radiusKm = radiusKm,
                            location = location,
                            availabilityFilter = availFilter,
                            maxPriceFilter = maxPriceFilter,
                            sortOption = sortOption,
                            results = emptyList(),
                            inventoryUiState = UiState.Success(emptyList<ShopInventory>()),
                            searchHistory = emptyList(),
                            onQueryChange = { searchQuery = it },
                            onSubmitSearch = onRequestSignIn,
                            onSelectRadius = { radiusKm = it },
                            onSelectAvailability = { availFilter = if (availFilter == it) null else it },
                            onSelectMaxPrice = { maxPriceFilter = it },
                            onSelectSort = { sortOption = it },
                            onOpenShop = { onRequestSignIn() },
                            onOpenOwnerRegister = onRequestSignIn
                        )

                        else -> DiscoverScreen(
                            location = location,
                            radiusKm = radiusKm,
                            isLocating = isLocating,
                            categories = BUILT_IN_SHOP_CATEGORIES,
                            selectedCategoryId = selectedCategoryId,
                            showMapView = showMapView,
                            nearbyShops = emptyList(),
                            shopsUiState = UiState.Success(emptyList<Shop>()),
                            favorites = emptyList(),
                            onSelectRadius = { radiusKm = it },
                            onSelectCategory = { selectedCategoryId = if (selectedCategoryId == it) null else it },
                            onToggleMapView = { showMapView = it },
                            onRequestGps = {
                                scope.launch {
                                    isLocating = true
                                    val gps = GeoUtils.fetchCurrentGpsLocation(context)
                                    isLocating = false
                                    if (gps != null) location = gps
                                }
                            },
                            onSelectManualLocation = { location = it },
                            onOpenSearch = { currentTab = NearbuyTab.SEARCH },
                            onOpenShopDetail = { onRequestSignIn() },
                            onToggleFavorite = { _, _ -> onRequestSignIn() },
                            onOpenOwnerRegister = onRequestSignIn,
                            onSuggestShop = onRequestSignIn
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedNearbuyShell(
    firebaseUser: FirebaseUser,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NearbuyViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NearbuyViewModel(
                    repository = NearbuyRepository(db),
                    rbacRepository = RbacRepository(db),
                    currentUserId = firebaseUser.uid,
                    firebaseUser = firebaseUser
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val canAccessOwner by viewModel.canAccessOwnerDashboard.collectAsStateWithLifecycle()
    val canAccessStaff by viewModel.canAccessStaffDashboard.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()
    val isLocating by viewModel.isLocating.collectAsStateWithLifecycle()

    val location by viewModel.location.collectAsStateWithLifecycle()
    val radiusKm by viewModel.radiusKm.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val showMapView by viewModel.showMapView.collectAsStateWithLifecycle()
    val categories by viewModel.mergedShopCategories.collectAsStateWithLifecycle()
    val nearbyShops by viewModel.nearbyShops.collectAsStateWithLifecycle()

    val shopsState by viewModel.approvedShops.collectAsStateWithLifecycle()
    val invState by viewModel.approvedInventory.collectAsStateWithLifecycle()
    val reviewsState by viewModel.publicReviews.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favorites.collectAsStateWithLifecycle()
    val historyState by viewModel.searchHistory.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val prodCatState by viewModel.productCategories.collectAsStateWithLifecycle()
    val catalogState by viewModel.catalogProducts.collectAsStateWithLifecycle()

    val ownerShopsState by viewModel.ownerShops.collectAsStateWithLifecycle()
    val ownerInvState by viewModel.ownerInventory.collectAsStateWithLifecycle()
    val ownerHistState by viewModel.ownerInventoryHistory.collectAsStateWithLifecycle()
    val merchantLogsState by viewModel.merchantSearchLogs.collectAsStateWithLifecycle()
    val ownerInvitesState by viewModel.ownerInvites.collectAsStateWithLifecycle()
    val ownerStaffState by viewModel.ownerStaff.collectAsStateWithLifecycle()

    val mySuggestionsState by viewModel.mySuggestions.collectAsStateWithLifecycle()
    val myClaimsState by viewModel.myClaims.collectAsStateWithLifecycle()
    val myStaffInvitesState by viewModel.myStaffInvites.collectAsStateWithLifecycle()
    val myStaffAssignmentsState by viewModel.myStaffAssignments.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val availFilter by viewModel.availabilityFilter.collectAsStateWithLifecycle()
    val maxPriceFilter by viewModel.maxPriceFilter.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val searchResults by viewModel.productSearchResults.collectAsStateWithLifecycle()

    val approvedShops = (shopsState as? UiState.Success<List<Shop>>)?.data.orEmpty()
    val approvedInv = (invState as? UiState.Success<List<ShopInventory>>)?.data.orEmpty()
    val publicReviews = (reviewsState as? UiState.Success<List<Review>>)?.data.orEmpty()
    val favorites = (favoritesState as? UiState.Success)?.data.orEmpty()
    val searchHistory = (historyState as? UiState.Success)?.data.orEmpty()
    val userProfile = (profileState as? UiState.Success)?.data
    val productCategories = (prodCatState as? UiState.Success)?.data.orEmpty()
    val catalogProducts = (catalogState as? UiState.Success)?.data.orEmpty()

    val ownerShops = (ownerShopsState as? UiState.Success)?.data.orEmpty()
    val ownerInv = (ownerInvState as? UiState.Success)?.data.orEmpty()
    val ownerHist = (ownerHistState as? UiState.Success)?.data.orEmpty()
    val merchantLogs = (merchantLogsState as? UiState.Success)?.data.orEmpty()
    val ownerInvites = (ownerInvitesState as? UiState.Success)?.data.orEmpty()
    val ownerStaff = (ownerStaffState as? UiState.Success)?.data.orEmpty()

    val mySuggestions = (mySuggestionsState as? UiState.Success)?.data.orEmpty()
    val myClaims = (myClaimsState as? UiState.Success)?.data.orEmpty()
    val myStaffInvites = (myStaffInvitesState as? UiState.Success)?.data.orEmpty()
    val myStaffAssignments = (myStaffAssignmentsState as? UiState.Success)?.data.orEmpty()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    var currentTab by remember { mutableStateOf(NearbuyTab.DISCOVER) }
    var selectedShopId by remember { mutableStateOf<String?>(null) }
    var showSuggestDialog by remember { mutableStateOf(false) }
    var editingSuggestion by remember { mutableStateOf<ShopSuggestion?>(null) }
    var showOwnerRegistrationRequest by remember { mutableStateOf(false) }

    // Role-based routing: customers see ONLY Discover, Search, Profile (no forced My Shop tab!)
    val visibleTabs = remember(isAdmin, canAccessOwner, canAccessStaff, showOwnerRegistrationRequest) {
        buildList {
            add(NearbuyTab.DISCOVER)
            add(NearbuyTab.SEARCH)
            if (canAccessOwner || showOwnerRegistrationRequest) add(NearbuyTab.MY_SHOP)
            if (canAccessStaff) add(NearbuyTab.STAFF)
            if (isAdmin) add(NearbuyTab.ADMIN)
            add(NearbuyTab.PROFILE)
        }
    }

    LaunchedEffect(visibleTabs) {
        if (currentTab !in visibleTabs) {
            currentTab = NearbuyTab.DISCOVER
        }
    }

    // Secondary Shop Detail destination with BackHandler inside ShopDetailScreen
    val activeDetailShop = remember(selectedShopId, approvedShops, ownerShops) {
        selectedShopId?.let { id ->
            approvedShops.firstOrNull { it.id == id } ?: ownerShops.firstOrNull { it.id == id }
        }
    }

    if (activeDetailShop != null) {
        val shopInv = remember(activeDetailShop.id, approvedInv, ownerInv) {
            (approvedInv.filter { it.shopId == activeDetailShop.id } +
                ownerInv.filter { it.shopId == activeDetailShop.id })
                .distinctBy { it.id }
        }
        val shopReviews = remember(activeDetailShop.id, publicReviews) {
            publicReviews.filter { it.shopId == activeDetailShop.id }
        }
        val isFav = favorites.any { it.shopId == activeDetailShop.id }
        val existingClaim = myClaims.firstOrNull { it.shopId == activeDetailShop.id }

        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
            ShopDetailScreen(
                shop = activeDetailShop,
                userLocation = location,
                inventory = shopInv,
                reviews = shopReviews,
                isFavorite = isFav,
                isBusy = isBusy,
                existingClaim = existingClaim,
                defaultEmail = firebaseUser.email ?: "",
                onBack = { selectedShopId = null },
                onToggleFavorite = { viewModel.toggleFavorite(activeDetailShop, isFav) },
                onSubmitReview = { rating, comment, onDone ->
                    viewModel.submitReview(activeDetailShop.id, rating, comment, onDone)
                },
                onSubmitClaim = { role, phone, email, notes, photoUri, onDone ->
                    viewModel.submitOwnershipClaim(
                        shop = activeDetailShop,
                        businessRole = role,
                        verificationPhone = phone,
                        verificationEmail = email,
                        evidenceNotes = notes,
                        evidencePhotoUri = photoUri,
                        onSuccess = onDone
                    )
                }
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.statusBarsPadding()) {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        NearbuyTab.DISCOVER -> DiscoverScreen(
                            location = location,
                            radiusKm = radiusKm,
                            isLocating = isLocating,
                            categories = categories,
                            selectedCategoryId = selectedCategoryId,
                            showMapView = showMapView,
                            nearbyShops = nearbyShops,
                            shopsUiState = shopsState,
                            favorites = favorites,
                            onSelectRadius = viewModel::setRadius,
                            onSelectCategory = viewModel::selectCategory,
                            onToggleMapView = viewModel::setShowMapView,
                            onRequestGps = { viewModel.fetchLiveGps(context) },
                            onSelectManualLocation = viewModel::setManualLocation,
                            onOpenSearch = { currentTab = NearbuyTab.SEARCH },
                            onOpenShopDetail = { selectedShopId = it },
                            onToggleFavorite = { swd, fav -> viewModel.toggleFavorite(swd.shop, fav) },
                            onOpenOwnerRegister = {
                                showOwnerRegistrationRequest = true
                                currentTab = NearbuyTab.MY_SHOP
                            },
                            onSuggestShop = {
                                editingSuggestion = null
                                showSuggestDialog = true
                            }
                        )

                        NearbuyTab.SEARCH -> SearchScreen(
                            query = searchQuery,
                            radiusKm = radiusKm,
                            location = location,
                            availabilityFilter = availFilter,
                            maxPriceFilter = maxPriceFilter,
                            sortOption = sortOption,
                            results = searchResults,
                            inventoryUiState = invState,
                            searchHistory = searchHistory,
                            onQueryChange = viewModel::setSearchQuery,
                            onSubmitSearch = viewModel::submitSearch,
                            onSelectRadius = viewModel::setRadius,
                            onSelectAvailability = viewModel::setAvailabilityFilter,
                            onSelectMaxPrice = viewModel::setMaxPriceFilter,
                            onSelectSort = viewModel::setSortOption,
                            onOpenShop = { selectedShopId = it },
                            onOpenOwnerRegister = {
                                showOwnerRegistrationRequest = true
                                currentTab = NearbuyTab.MY_SHOP
                            }
                        )

                        NearbuyTab.MY_SHOP -> OwnerDashboardScreen(
                            ownerShops = ownerShops,
                            ownerInventory = ownerInv,
                            inventoryHistory = ownerHist,
                            searchLogs = merchantLogs,
                            ownerInvites = ownerInvites,
                            ownerStaff = ownerStaff,
                            categories = categories,
                            productCategories = productCategories,
                            catalogProducts = catalogProducts,
                            currentLocation = location,
                            isBusy = isBusy,
                            onRegisterShop = viewModel::registerShop,
                            onUpdateShop = viewModel::updateShop,
                            onToggleShopOpen = viewModel::toggleShopOpen,
                            onDeleteShop = viewModel::deleteShop,
                            onAddInventory = viewModel::addProductInventory,
                            onUpdateInventory = viewModel::updateInventory,
                            onDeleteInventory = viewModel::deleteInventory,
                            onInviteStaff = viewModel::inviteStaff,
                            onUpdateStaffPermissions = viewModel::updateStaffPermissions
                        )

                        NearbuyTab.STAFF -> StaffDashboardScreen(
                            assignments = myStaffAssignments,
                            pendingInvites = myStaffInvites,
                            approvedShops = approvedShops,
                            approvedInventory = approvedInv,
                            isBusy = isBusy,
                            onAcceptInvite = viewModel::acceptStaffInvite,
                            onToggleShopOpen = viewModel::staffToggleShopOpen,
                            onUpdateInventoryFull = viewModel::updateInventory,
                            onUpdatePriceOnly = viewModel::staffUpdatePriceOnly
                        )

                        NearbuyTab.ADMIN -> {
                            val adminShopsState by viewModel.adminAllShops.collectAsStateWithLifecycle()
                            val adminUsersState by viewModel.adminAllUsers.collectAsStateWithLifecycle()
                            val adminInvState by viewModel.adminAllInventory.collectAsStateWithLifecycle()
                            val adminHistState by viewModel.adminAllHistory.collectAsStateWithLifecycle()
                            val adminShopCatsState by viewModel.adminAllShopCategories.collectAsStateWithLifecycle()
                            val adminProdCatsState by viewModel.adminAllProductCategories.collectAsStateWithLifecycle()
                            val adminSugState by viewModel.adminAllSuggestions.collectAsStateWithLifecycle()
                            val adminClaimsState by viewModel.adminAllClaims.collectAsStateWithLifecycle()
                            val adminAuditState by viewModel.adminAuditLogs.collectAsStateWithLifecycle()

                            AdminDashboardScreen(
                                isAdmin = isAdmin,
                                allShops = (adminShopsState as? UiState.Success)?.data.orEmpty(),
                                allUsers = (adminUsersState as? UiState.Success)?.data.orEmpty(),
                                allInventory = (adminInvState as? UiState.Success)?.data.orEmpty(),
                                allHistory = (adminHistState as? UiState.Success)?.data.orEmpty(),
                                shopCategories = (adminShopCatsState as? UiState.Success)?.data.orEmpty(),
                                productCategories = (adminProdCatsState as? UiState.Success)?.data.orEmpty(),
                                allSuggestions = (adminSugState as? UiState.Success)?.data.orEmpty(),
                                allClaims = (adminClaimsState as? UiState.Success)?.data.orEmpty(),
                                auditLogs = (adminAuditState as? UiState.Success)?.data.orEmpty(),
                                isBusy = isBusy,
                                onApproveShop = viewModel::adminApproveShop,
                                onAddShopCategory = viewModel::adminAddShopCategory,
                                onToggleShopCategory = viewModel::adminToggleShopCategory,
                                onAddProductCategory = viewModel::adminAddProductCategory,
                                onToggleProductCategory = viewModel::adminToggleProductCategory,
                                onUpdateUser = viewModel::adminUpdateUser,
                                onModerateSuggestion = viewModel::adminModerateSuggestion,
                                onDecideClaim = viewModel::adminDecideClaim
                            )
                        }

                        NearbuyTab.PROFILE -> ProfileScreen(
                            displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "Nearbuy User",
                            email = firebaseUser.email ?: "",
                            photoUrl = firebaseUser.photoUrl?.toString(),
                            profile = userProfile,
                            isAdmin = isAdmin,
                            canAccessOwnerDashboard = canAccessOwner,
                            canAccessStaffDashboard = canAccessStaff,
                            ownerShops = ownerShops,
                            mySuggestions = mySuggestions,
                            myClaims = myClaims,
                            myStaffInvites = myStaffInvites,
                            location = location,
                            radiusKm = radiusKm,
                            favorites = favorites,
                            isBusy = isBusy,
                            onOpenShop = { selectedShopId = it },
                            onOpenOwnerDashboard = {
                                showOwnerRegistrationRequest = true
                                currentTab = NearbuyTab.MY_SHOP
                            },
                            onOpenStaffDashboard = { currentTab = NearbuyTab.STAFF },
                            onOpenAdminDashboard = { currentTab = NearbuyTab.ADMIN },
                            onRegisterShopRequest = {
                                showOwnerRegistrationRequest = true
                                currentTab = NearbuyTab.MY_SHOP
                            },
                            onSuggestShop = {
                                editingSuggestion = null
                                showSuggestDialog = true
                            },
                            onResubmitSuggestion = { sug ->
                                editingSuggestion = sug
                                showSuggestDialog = true
                            },
                            onAcceptStaffInvite = viewModel::acceptStaffInvite,
                            onSignOut = {
                                signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSuggestDialog && categories.isNotEmpty()) {
        val target = editingSuggestion
        SuggestShopDialog(
            existing = target,
            categories = categories,
            defaultLocation = location,
            isBusy = isBusy,
            onDismiss = {
                showSuggestDialog = false
                editingSuggestion = null
            },
            onSubmit = { name, cat, addr, phone, notes, lat, lng ->
                if (target == null) {
                    viewModel.submitShopSuggestion(name, cat, addr, phone, notes, lat, lng) {
                        showSuggestDialog = false
                    }
                } else {
                    viewModel.resubmitSuggestion(target.id, name, cat, addr, phone, notes, lat, lng) {
                        showSuggestDialog = false
                        editingSuggestion = null
                    }
                }
            }
        )
    }
}
