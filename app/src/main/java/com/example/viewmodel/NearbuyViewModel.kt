package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApprovalStatus
import com.example.data.AvailabilityStatus
import com.example.data.AuditLog
import com.example.data.BUILT_IN_SHOP_CATEGORIES
import com.example.data.BOOTSTRAP_SUPER_ADMIN_EMAIL
import com.example.data.CategoryDisplay
import com.example.data.FavoriteShop
import com.example.data.GeoLocationState
import com.example.data.GeoUtils
import com.example.data.InventoryHistory
import com.example.data.InventorySearchResult
import com.example.data.NearbuyRepository
import com.example.data.OwnershipClaim
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductSearchEngine
import com.example.data.ProductSortOption
import com.example.data.RbacRepository
import com.example.data.Review
import com.example.data.SearchHistoryEntry
import com.example.data.SearchLog
import com.example.data.Shop
import com.example.data.ShopCategory
import com.example.data.ShopInventory
import com.example.data.ShopInvite
import com.example.data.ShopStaff
import com.example.data.ShopSuggestion
import com.example.data.ShopWithDistance
import com.example.data.SuggestionStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NearbuyViewModel(
    private val repository: NearbuyRepository,
    private val rbacRepository: RbacRepository,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(
        firebaseUser.isEmailVerified && firebaseUser.email == BOOTSTRAP_SUPER_ADMIN_EMAIL
    )
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _isLocating = MutableStateFlow(false)
    val isLocating: StateFlow<Boolean> = _isLocating.asStateFlow()

    // Discovery Location & Filters
    private val _location = MutableStateFlow(GeoLocationState())
    val location: StateFlow<GeoLocationState> = _location.asStateFlow()

    private val _radiusKm = MutableStateFlow(5)
    val radiusKm: StateFlow<Int> = _radiusKm.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _showMapView = MutableStateFlow(false)
    val showMapView: StateFlow<Boolean> = _showMapView.asStateFlow()

    // Product Search Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _availabilityFilter = MutableStateFlow<AvailabilityStatus?>(null)
    val availabilityFilter: StateFlow<AvailabilityStatus?> = _availabilityFilter.asStateFlow()

    private val _maxPriceFilter = MutableStateFlow<Double?>(null)
    val maxPriceFilter: StateFlow<Double?> = _maxPriceFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(ProductSortOption.NEAREST)
    val sortOption: StateFlow<ProductSortOption> = _sortOption.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(firebaseUser)
            val adminStatus = repository.checkAdminMarker(currentUserId)
            _isAdmin.value = adminStatus
        }
    }

    // --- SAFE FLOW WRAPPER (Two-Tier Cancellation Unwrapping) ---

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError, "Failed to load $label")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("profile")

    val approvedShops: StateFlow<UiState<List<Shop>>> =
        repository.observeApprovedShops().asUiState("nearby shops")

    val approvedInventory: StateFlow<UiState<List<ShopInventory>>> =
        repository.observeApprovedInventory().asUiState("product inventory")

    val publicReviews: StateFlow<UiState<List<Review>>> =
        repository.observeAllPublicReviews().asUiState("reviews")

    val favorites: StateFlow<UiState<List<FavoriteShop>>> =
        repository.observeFavorites(currentUserId).asUiState("favorites")

    val searchHistory: StateFlow<UiState<List<SearchHistoryEntry>>> =
        repository.observeSearchHistory(currentUserId).asUiState("search history")

    val customShopCategories: StateFlow<UiState<List<ShopCategory>>> =
        repository.observeShopCategories().asUiState("shop categories")

    val productCategories: StateFlow<UiState<List<ProductCategory>>> =
        repository.observeProductCategories().asUiState("product categories")

    val catalogProducts: StateFlow<UiState<List<Product>>> =
        repository.observePublicCatalogProducts().asUiState("product catalog")

    // Owner streams
    val ownerShops: StateFlow<UiState<List<Shop>>> =
        repository.observeOwnerShops(currentUserId).asUiState("my shops")

    val ownerInventory: StateFlow<UiState<List<ShopInventory>>> =
        repository.observeOwnerInventory(currentUserId).asUiState("my inventory")

    val ownerInventoryHistory: StateFlow<UiState<List<InventoryHistory>>> =
        repository.observeOwnerInventoryHistory(currentUserId).asUiState("inventory history")

    val merchantSearchLogs: StateFlow<UiState<List<SearchLog>>> =
        repository.observeMerchantSearchLogs().asUiState("customer searches")

    // RBAC streams: Suggestions, Claims, Staff Invites & Assignments
    val mySuggestions: StateFlow<UiState<List<ShopSuggestion>>> =
        rbacRepository.observeMySuggestions(currentUserId).asUiState("my suggestions")

    val myClaims: StateFlow<UiState<List<OwnershipClaim>>> =
        rbacRepository.observeMyClaims(currentUserId).asUiState("my claims")

    val myStaffInvites: StateFlow<UiState<List<ShopInvite>>> =
        rbacRepository.observeMyStaffInvites(
            if (firebaseUser.isEmailVerified) (firebaseUser.email ?: "") else ""
        ).asUiState("staff invites")

    val myStaffAssignments: StateFlow<UiState<List<ShopStaff>>> =
        rbacRepository.observeMyStaffAssignments(currentUserId).asUiState("staff assignments")

    val ownerInvites: StateFlow<UiState<List<ShopInvite>>> =
        rbacRepository.observeOwnerInvites(currentUserId).asUiState("sent staff invites")

    val ownerStaff: StateFlow<UiState<List<ShopStaff>>> =
        rbacRepository.observeOwnerStaff(currentUserId).asUiState("shop staff")

    // Admin streams (collected only when Admin Dashboard is composed for verified admin)
    val adminAllShops: StateFlow<UiState<List<Shop>>> by lazy {
        repository.observeAllShopsForAdmin().asUiState("all shops")
    }

    val adminAllUsers: StateFlow<UiState<List<UserProfile>>> by lazy {
        repository.observeAllUsersForAdmin().asUiState("users")
    }

    val adminAllInventory: StateFlow<UiState<List<ShopInventory>>> by lazy {
        repository.observeAllInventoryForAdmin().asUiState("all inventory")
    }

    val adminAllHistory: StateFlow<UiState<List<InventoryHistory>>> by lazy {
        repository.observeAllInventoryHistoryForAdmin().asUiState("platform activity")
    }

    val adminAllShopCategories: StateFlow<UiState<List<ShopCategory>>> by lazy {
        repository.observeAllShopCategoriesForAdmin().asUiState("admin shop categories")
    }

    val adminAllProductCategories: StateFlow<UiState<List<ProductCategory>>> by lazy {
        repository.observeAllProductCategoriesForAdmin().asUiState("admin product categories")
    }

    val adminAllSuggestions: StateFlow<UiState<List<ShopSuggestion>>> by lazy {
        rbacRepository.observeAllSuggestionsForAdmin().asUiState("shop suggestions")
    }

    val adminAllClaims: StateFlow<UiState<List<OwnershipClaim>>> by lazy {
        rbacRepository.observeAllClaimsForAdmin().asUiState("ownership claims")
    }

    val adminAuditLogs: StateFlow<UiState<List<AuditLog>>> by lazy {
        rbacRepository.observeAuditLogsForAdmin().asUiState("audit logs")
    }

    // Computed effective user role & dashboard visibility flags
    val userRole: StateFlow<UserRole> = combine(userProfile, isAdmin) { profileState, admin ->
        if (admin) UserRole.SUPER_ADMIN
        else UserRole.fromRaw((profileState as? UiState.Success)?.data?.role)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = if (_isAdmin.value) UserRole.SUPER_ADMIN else UserRole.CUSTOMER
    )

    val canAccessOwnerDashboard: StateFlow<Boolean> = combine(
        userRole,
        isAdmin,
        ownerShops
    ) { role, admin, shopsState ->
        val shops = (shopsState as? UiState.Success)?.data.orEmpty()
        val hasApprovedShop = shops.any { it.approvalStatus == ApprovalStatus.APPROVED.name }
        admin || role == UserRole.SHOP_OWNER || hasApprovedShop
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = _isAdmin.value
    )

    val canAccessStaffDashboard: StateFlow<Boolean> = combine(
        userRole,
        myStaffAssignments
    ) { role, staffState ->
        val assignments = (staffState as? UiState.Success)?.data.orEmpty()
        role == UserRole.SHOP_STAFF || assignments.isNotEmpty()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = false
    )

    // Combined Category List: 12 built-in + custom Firestore additions
    val mergedShopCategories: StateFlow<List<CategoryDisplay>> =
        customShopCategories.map { state ->
            val remote = (state as? UiState.Success)?.data.orEmpty()
            val byId = LinkedHashMap<String, CategoryDisplay>()
            BUILT_IN_SHOP_CATEGORIES.forEach { byId[it.id] = it }
            remote.forEach { cat ->
                if (cat.active) {
                    byId[cat.id] = CategoryDisplay(cat.id, cat.name, cat.iconKey, cat.sortOrder.toInt())
                }
            }
            byId.values.sortedBy { it.sortOrder }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = BUILT_IN_SHOP_CATEGORIES
        )

    // Nearby Shops with Haversine distance, bearing, live ratings, and in-stock counts
    val nearbyShops: StateFlow<List<ShopWithDistance>> = combine(
        approvedShops,
        approvedInventory,
        publicReviews,
        location,
        radiusKm,
        selectedCategoryId
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val shops = (values[0] as? UiState.Success<List<Shop>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val inv = (values[1] as? UiState.Success<List<ShopInventory>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val reviews = (values[2] as? UiState.Success<List<Review>>)?.data.orEmpty()
        val loc = values[3] as GeoLocationState
        val radius = values[4] as Int
        val catFilter = values[5] as String?

        val invByShop = inv.groupBy { it.shopId }
        val reviewsByShop = reviews.groupBy { it.shopId }

        shops.mapNotNull { shop ->
            if (catFilter != null && shop.categoryId != catFilter) return@mapNotNull null
            val dist = GeoUtils.haversineKm(loc.latitude, loc.longitude, shop.latitude, shop.longitude)
            if (dist > radius.toDouble()) return@mapNotNull null
            val bearing = GeoUtils.bearingDegrees(loc.latitude, loc.longitude, shop.latitude, shop.longitude)
            val shopInv = invByShop[shop.id].orEmpty()
            val inStock = shopInv.count { it.availabilityStatus != AvailabilityStatus.OUT_OF_STOCK.name }
            val shopReviews = reviewsByShop[shop.id].orEmpty()
            val avgRating = if (shopReviews.isNotEmpty()) {
                shopReviews.map { it.rating }.average()
            } else shop.ratingAvg
            ShopWithDistance(
                shop = shop,
                distanceKm = dist,
                bearingDeg = bearing,
                inStockCount = inStock,
                matchingProductCount = shopInv.size,
                computedRating = avgRating,
                computedReviewCount = shopReviews.size
            )
        }.sortedBy { it.distanceKm }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    // Real-time Product Search Results across all approved shop inventories
    val productSearchResults: StateFlow<List<InventorySearchResult>> = combine(
        approvedInventory,
        approvedShops,
        location,
        searchQuery,
        radiusKm,
        availabilityFilter,
        maxPriceFilter,
        sortOption
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val inv = (values[0] as? UiState.Success<List<ShopInventory>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val shops = (values[1] as? UiState.Success<List<Shop>>)?.data.orEmpty()
        val loc = values[2] as GeoLocationState
        val query = values[3] as String
        val radius = values[4] as Int
        val avail = values[5] as AvailabilityStatus?
        val maxPrice = values[6] as Double?
        val sort = values[7] as ProductSortOption

        ProductSearchEngine.searchAndFilter(
            inventory = inv,
            shopsById = shops.associateBy { it.id },
            userLocation = loc,
            query = query,
            radiusKm = radius,
            availabilityFilter = avail,
            maxPrice = maxPrice,
            sortOption = sort
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    // --- UI ACTIONS ---

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setRadius(km: Int) {
        _radiusKm.value = km
        val loc = _location.value
        viewModelScope.launch {
            repository.updateUserPreferences(loc.label, loc.latitude, loc.longitude, km)
        }
    }

    fun setManualLocation(newLocation: GeoLocationState) {
        _location.value = newLocation
        viewModelScope.launch {
            repository.updateUserPreferences(
                newLocation.label,
                newLocation.latitude,
                newLocation.longitude,
                _radiusKm.value
            )
        }
        _snackbarMessage.value = "Location set to ${newLocation.label}"
    }

    fun fetchLiveGps(context: Context) {
        viewModelScope.launch {
            _isLocating.value = true
            val gps = GeoUtils.fetchCurrentGpsLocation(context)
            _isLocating.value = false
            if (gps != null) {
                _location.value = gps
                repository.updateUserPreferences(gps.label, gps.latitude, gps.longitude, _radiusKm.value)
                _snackbarMessage.value = "Updated to your live GPS location"
            } else {
                _snackbarMessage.value = "GPS unavailable right now. You can pick a location manually."
            }
        }
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = if (_selectedCategoryId.value == categoryId) null else categoryId
    }

    fun setShowMapView(showMap: Boolean) {
        _showMapView.value = showMap
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun submitSearch() {
        val q = _searchQuery.value.trim()
        if (q.length < 2) return
        val count = productSearchResults.value.size
        viewModelScope.launch {
            repository.recordSearchQuery(q, _radiusKm.value, count)
        }
    }

    fun setAvailabilityFilter(status: AvailabilityStatus?) {
        _availabilityFilter.value = if (_availabilityFilter.value == status) null else status
    }

    fun setMaxPriceFilter(maxPrice: Double?) {
        _maxPriceFilter.value = maxPrice
    }

    fun setSortOption(option: ProductSortOption) {
        _sortOption.value = option
    }

    fun toggleFavorite(shop: Shop, isCurrentlyFav: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleFavorite(shop, isCurrentlyFav)
            res.onSuccess {
                _snackbarMessage.value = if (isCurrentlyFav) "Removed from favorites" else "Saved ${shop.name}"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update favorite")
            }
        }
    }

    fun submitReview(shopId: String, rating: Int, comment: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.submitReview(shopId, rating, comment)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Review published!"
                onDone()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to post review")
            }
        }
    }

    // --- OWNER MUTATIONS ---

    fun registerShop(
        name: String,
        category: CategoryDisplay,
        address: String,
        phone: String,
        contactEmail: String,
        description: String,
        latitude: Double,
        longitude: Double,
        openingHours: String,
        logoUri: String,
        coverPhotoUri: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.registerShop(
                name = name,
                categoryId = category.id,
                categoryName = category.name,
                address = address,
                phone = phone,
                contactEmail = contactEmail,
                description = description,
                latitude = latitude,
                longitude = longitude,
                openingHours = openingHours,
                logoUri = logoUri,
                coverPhotoUri = coverPhotoUri,
                autoApproveIfAdmin = _isAdmin.value
            )
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = if (_isAdmin.value) {
                    "Shop registered & live on Nearbuy!"
                } else {
                    "Shop submitted! Awaiting Super Admin approval."
                }
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to register shop")
            }
        }
    }

    fun updateShop(
        shop: Shop,
        name: String,
        category: CategoryDisplay,
        address: String,
        phone: String,
        contactEmail: String,
        description: String,
        latitude: Double,
        longitude: Double,
        openingHours: String,
        openNow: Boolean,
        logoUri: String,
        coverPhotoUri: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.updateShop(
                shop = shop,
                name = name,
                categoryId = category.id,
                categoryName = category.name,
                address = address,
                phone = phone,
                contactEmail = contactEmail,
                description = description,
                latitude = latitude,
                longitude = longitude,
                openingHours = openingHours,
                openNow = openNow,
                logoUri = logoUri,
                coverPhotoUri = coverPhotoUri
            )
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Shop updated successfully"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update shop")
            }
        }
    }

    fun toggleShopOpen(shop: Shop, openNow: Boolean) {
        viewModelScope.launch {
            repository.toggleShopOpenStatus(shop, openNow).onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update shop hours status")
            }
        }
    }

    fun deleteShop(shop: Shop) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.deleteShop(shop)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Deleted ${shop.name}"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to delete shop")
            }
        }
    }

    fun addProductInventory(
        shop: Shop,
        existingProduct: Product?,
        productName: String,
        brand: String,
        categoryName: String,
        unit: String,
        aliasesCsv: String,
        price: Double,
        quantity: Long,
        status: AvailabilityStatus,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.addProductToShopInventory(
                shop = shop,
                existingProduct = existingProduct,
                productName = productName,
                brand = brand,
                categoryName = categoryName,
                unit = unit,
                aliasesCsv = aliasesCsv,
                price = price,
                quantity = quantity,
                status = status
            )
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Product added to ${shop.name}"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to add product")
            }
        }
    }

    fun updateInventory(
        item: ShopInventory,
        price: Double,
        quantity: Long,
        status: AvailabilityStatus,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.updateInventoryItem(item, price, quantity, status)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Updated ${item.productName} (${status.label})"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update inventory")
            }
        }
    }

    fun deleteInventory(item: ShopInventory) {
        viewModelScope.launch {
            repository.deleteInventoryItem(item).onSuccess {
                _snackbarMessage.value = "Removed ${item.productName}"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to delete item")
            }
        }
    }

    // --- ADMIN MUTATIONS ---

    fun adminApproveShop(shopId: String, status: ApprovalStatus) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.adminSetShopApproval(shopId, status)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Shop marked ${status.label}"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update approval status")
            }
        }
    }

    fun adminAddShopCategory(name: String, iconKey: String, sortOrder: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.addShopCategory(name, iconKey, sortOrder)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Added category '$name'"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to add category")
            }
        }
    }

    fun adminToggleShopCategory(catId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleShopCategoryActive(catId, active).onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update category")
            }
        }
    }

    fun adminAddProductCategory(name: String, description: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.addProductCategory(name, description)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Added product category '$name'"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to add product category")
            }
        }
    }

    fun adminToggleProductCategory(catId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleProductCategoryActive(catId, active).onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update product category")
            }
        }
    }

    fun adminUpdateUser(userId: String, role: UserRole, suspended: Boolean) {
        viewModelScope.launch {
            repository.adminUpdateUser(userId, role, suspended).onSuccess {
                _snackbarMessage.value = "Updated user account"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update user")
            }
        }
    }

    // --- RBAC: SUGGESTIONS, CLAIMS, STAFF ---

    fun submitShopSuggestion(
        name: String,
        category: CategoryDisplay,
        address: String,
        phone: String,
        notes: String,
        lat: Double,
        lng: Double,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = rbacRepository.submitShopSuggestion(
                name = name,
                categoryId = category.id,
                categoryName = category.name,
                address = address,
                phone = phone,
                notes = notes,
                latitude = lat,
                longitude = lng
            )
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Suggestion submitted for admin review!"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to submit suggestion")
            }
        }
    }

    fun resubmitSuggestion(
        suggestionId: String,
        name: String,
        category: CategoryDisplay,
        address: String,
        phone: String,
        notes: String,
        lat: Double,
        lng: Double,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = rbacRepository.resubmitSuggestion(
                suggestionId = suggestionId,
                name = name,
                categoryId = category.id,
                categoryName = category.name,
                address = address,
                phone = phone,
                notes = notes,
                latitude = lat,
                longitude = lng
            )
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Updated suggestion resubmitted!"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to resubmit suggestion")
            }
        }
    }

    fun submitOwnershipClaim(
        shop: Shop,
        businessRole: String,
        verificationPhone: String,
        verificationEmail: String,
        evidenceNotes: String,
        evidencePhotoUri: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = rbacRepository.submitOwnershipClaim(
                shop = shop,
                businessRole = businessRole,
                verificationPhone = verificationPhone,
                verificationEmail = verificationEmail,
                evidenceNotes = evidenceNotes,
                evidencePhotoUri = evidencePhotoUri
            )
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Ownership claim submitted for verification!"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to submit claim")
            }
        }
    }

    fun inviteStaff(
        shop: Shop,
        staffEmail: String,
        canEditInventory: Boolean,
        canUpdatePrices: Boolean,
        canToggleOpen: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = rbacRepository.inviteStaff(
                shop = shop,
                staffEmail = staffEmail,
                canEditInventory = canEditInventory,
                canUpdatePrices = canUpdatePrices,
                canToggleOpen = canToggleOpen
            )
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Staff invitation sent to $staffEmail"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to invite staff")
            }
        }
    }

    fun acceptStaffInvite(invite: ShopInvite) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = rbacRepository.acceptStaffInvite(invite)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Joined ${invite.shopName} as staff!"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to accept invite")
            }
        }
    }

    fun updateStaffPermissions(
        staff: ShopStaff,
        canEditInventory: Boolean,
        canUpdatePrices: Boolean,
        canToggleOpen: Boolean,
        active: Boolean
    ) {
        viewModelScope.launch {
            rbacRepository.updateStaffPermissions(
                staff = staff,
                canEditInventory = canEditInventory,
                canUpdatePrices = canUpdatePrices,
                canToggleOpen = canToggleOpen,
                active = active
            ).onSuccess {
                _snackbarMessage.value = if (active) "Updated staff permissions" else "Revoked staff access"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update staff")
            }
        }
    }

    fun staffUpdatePriceOnly(item: ShopInventory, newPrice: Double, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.staffUpdatePriceOnly(item, newPrice)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Updated price for ${item.productName}"
                onSuccess()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update price")
            }
        }
    }

    fun staffToggleShopOpen(shopId: String, openNow: Boolean) {
        viewModelScope.launch {
            repository.staffToggleShopOpen(shopId, openNow).onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Not permitted to change shop hours")
            }
        }
    }

    fun adminModerateSuggestion(
        suggestion: ShopSuggestion,
        newStatus: SuggestionStatus,
        adminNote: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = rbacRepository.adminModerateSuggestion(suggestion, newStatus, adminNote)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = if (newStatus == SuggestionStatus.APPROVED) {
                    "Approved '${suggestion.name}' as unclaimed listing"
                } else {
                    "Suggestion marked ${newStatus.label}"
                }
                onDone()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update suggestion")
            }
        }
    }

    fun adminDecideClaim(
        claim: OwnershipClaim,
        approve: Boolean,
        adminNote: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = rbacRepository.adminDecideClaim(claim, approve, adminNote)
            _isActionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = if (approve) {
                    "Ownership transferred to ${claim.claimantName}"
                } else {
                    "Claim rejected"
                }
                onDone()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to process claim")
            }
        }
    }

    companion object {
        private const val TAG = "NearbuyVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
