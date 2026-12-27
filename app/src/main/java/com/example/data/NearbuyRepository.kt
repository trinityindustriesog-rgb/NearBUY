package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NearbuyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")
    }

    private fun isAdminUser(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified && user.email == BOOTSTRAP_SUPER_ADMIN_EMAIL
    }

    // --- USER PROFILE ---

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Nearbuy User").take(80),
                    "email" to (user.email ?: "").take(160),
                    "photoUrl" to (user.photoUrl?.toString() ?: "").take(600),
                    "role" to UserRole.CUSTOMER.name,
                    "preferredRadiusKm" to 5L,
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.displayName?.takeIf { it.isNotBlank() }?.let {
                    updates["displayName"] = it.take(80)
                }
                user.email?.takeIf { it.isNotBlank() }?.let {
                    updates["email"] = it.take(160)
                }
                user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let {
                    updates["photoUrl"] = it.take(600)
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun checkAdminMarker(userId: String): Boolean {
        val user = auth.currentUser
        if (isAdminUser(user)) return true
        return try {
            db.collection("admins").document(userId).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun updateUserPreferences(
        locationName: String,
        lat: Double,
        lng: Double,
        radiusKm: Int
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            require(radiusKm in RADIUS_OPTIONS) { "Invalid radius selected." }
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "savedLocationName" to locationName.trim().take(120),
                    "savedLat" to lat.coerceIn(-90.0, 90.0),
                    "savedLng" to lng.coerceIn(-180.0, 180.0),
                    "preferredRadiusKm" to radiusKm.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CATEGORIES ---

    fun observeShopCategories(): Flow<List<ShopCategory>> = flow {
        val uid = requireUserId()
        val path = "shop_categories"
        emitAll(
            db.collection("shop_categories")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllShopCategoriesForAdmin(): Flow<List<ShopCategory>> = flow {
        val uid = requireUserId()
        val path = "shop_categories"
        emitAll(
            db.collection("shop_categories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeProductCategories(): Flow<List<ProductCategory>> = flow {
        val uid = requireUserId()
        val path = "product_categories"
        emitAll(
            db.collection("product_categories")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllProductCategoriesForAdmin(): Flow<List<ProductCategory>> = flow {
        val uid = requireUserId()
        val path = "product_categories"
        emitAll(
            db.collection("product_categories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addShopCategory(name: String, iconKey: String, sortOrder: Int): Result<Unit> {
        val cleanName = name.trim().take(60)
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "cat_${System.currentTimeMillis()}" }
        val path = "shop_categories/$slug"
        return try {
            requireUserId()
            require(cleanName.length >= 2) { "Category name must be at least 2 characters." }
            db.collection("shop_categories").document(slug).set(
                mapOf(
                    "name" to cleanName,
                    "iconKey" to iconKey.ifBlank { "store" }.take(40),
                    "sortOrder" to sortOrder.coerceIn(0, 1000).toLong(),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleShopCategoryActive(categoryId: String, active: Boolean): Result<Unit> {
        val path = "shop_categories/$categoryId"
        return try {
            requireUserId()
            db.collection("shop_categories").document(categoryId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addProductCategory(name: String, description: String): Result<Unit> {
        val cleanName = name.trim().take(60)
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "pcat_${System.currentTimeMillis()}" }
        val path = "product_categories/$slug"
        return try {
            requireUserId()
            require(cleanName.length >= 2) { "Product category name must be at least 2 characters." }
            val payload = mutableMapOf<String, Any>(
                "name" to cleanName,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (description.isNotBlank()) {
                payload["description"] = description.trim().take(200)
            }
            db.collection("product_categories").document(slug).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleProductCategoryActive(categoryId: String, active: Boolean): Result<Unit> {
        val path = "product_categories/$categoryId"
        return try {
            requireUserId()
            db.collection("product_categories").document(categoryId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SHOPS ---

    fun observeApprovedShops(): Flow<List<Shop>> = flow {
        val uid = requireUserId()
        val path = "shops"
        emitAll(
            db.collection("shops")
                .whereEqualTo("approvalStatus", ApprovalStatus.APPROVED.name)
                .snapshots()
                .map { snap -> snap.toObjects(Shop::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeOwnerShops(ownerId: String): Flow<List<Shop>> = flow {
        val path = "shops"
        emitAll(
            db.collection("shops")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap -> snap.toObjects(Shop::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, ownerId)
                    throw error
                }
        )
    }

    fun observeAllShopsForAdmin(): Flow<List<Shop>> = flow {
        val uid = requireUserId()
        val path = "shops"
        emitAll(
            db.collection("shops")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Shop::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun registerShop(
        name: String,
        categoryId: String,
        categoryName: String,
        address: String,
        phone: String,
        contactEmail: String,
        description: String,
        latitude: Double,
        longitude: Double,
        openingHours: String,
        logoUri: String,
        coverPhotoUri: String,
        autoApproveIfAdmin: Boolean
    ): Result<String> {
        var path = "shops"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanAddress = address.trim().take(250)
            require(cleanName.length >= 2) { "Shop name must be at least 2 characters." }
            require(cleanAddress.length >= 3) { "Please enter a valid address." }
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Invalid GPS coordinates." }

            val docRef = db.collection("shops").document()
            path = docRef.path
            val approval = if (autoApproveIfAdmin && isAdminUser(auth.currentUser)) {
                ApprovalStatus.APPROVED.name
            } else {
                ApprovalStatus.PENDING.name
            }
            val payload = mutableMapOf<String, Any>(
                "ownerId" to uid,
                "ownershipStatus" to OwnershipStatus.CLAIMED.name,
                "name" to cleanName,
                "categoryId" to categoryId.trim().take(80),
                "categoryName" to categoryName.trim().take(60),
                "address" to cleanAddress,
                "latitude" to latitude,
                "longitude" to longitude,
                "openingHours" to openingHours.trim().ifBlank { "09:00 - 20:00" }.take(160),
                "openNow" to true,
                "approvalStatus" to approval,
                "ratingAvg" to 0.0,
                "ratingCount" to 0L,
                "activeProductCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) payload["phone"] = phone.trim().take(30)
            if (contactEmail.isNotBlank()) payload["contactEmail"] = contactEmail.trim().take(120)
            if (description.isNotBlank()) payload["description"] = description.trim().take(500)
            if (logoUri.isNotBlank() && logoUri.length <= 600) payload["logoUri"] = logoUri.trim()
            if (coverPhotoUri.isNotBlank() && coverPhotoUri.length <= 600) payload["coverPhotoUri"] = coverPhotoUri.trim()

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShop(
        shop: Shop,
        name: String,
        categoryId: String,
        categoryName: String,
        address: String,
        phone: String,
        contactEmail: String,
        description: String,
        latitude: Double,
        longitude: Double,
        openingHours: String,
        openNow: Boolean,
        logoUri: String,
        coverPhotoUri: String
    ): Result<Unit> {
        val path = "shops/${shop.id}"
        return try {
            val uid = requireUserId()
            check(shop.ownerId == uid || isAdminUser(auth.currentUser)) { "Only the owner can edit this shop." }
            val cleanName = name.trim().take(100)
            val cleanAddress = address.trim().take(250)
            require(cleanName.length >= 2 && cleanAddress.length >= 3) { "Please enter valid shop name and address." }

            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "categoryId" to categoryId.trim().take(80),
                "categoryName" to categoryName.trim().take(60),
                "address" to cleanAddress,
                "phone" to phone.trim().take(30),
                "contactEmail" to contactEmail.trim().take(120),
                "description" to description.trim().take(500),
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "openingHours" to openingHours.trim().take(160),
                "openNow" to openNow,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (logoUri.isNotBlank() && logoUri.length <= 600) updates["logoUri"] = logoUri.trim()
            if (coverPhotoUri.isNotBlank() && coverPhotoUri.length <= 600) updates["coverPhotoUri"] = coverPhotoUri.trim()

            // If previously rejected, allow resubmission to PENDING
            if (shop.approvalStatus == ApprovalStatus.REJECTED.name) {
                updates["approvalStatus"] = ApprovalStatus.PENDING.name
            }

            db.collection("shops").document(shop.id).update(updates).await()

            // Keep denormalized shop fields synced in owner's shop_inventory rows
            val invDocs = db.collection("shop_inventory")
                .whereEqualTo("shopId", shop.id)
                .whereEqualTo("shopOwnerId", shop.ownerId)
                .get()
                .await()
            if (!invDocs.isEmpty) {
                val batch = db.batch()
                invDocs.documents.forEach { d ->
                    batch.update(
                        d.reference,
                        mapOf(
                            "shopName" to cleanName,
                            "shopCategoryId" to categoryId.trim().take(80),
                            "shopLat" to latitude.coerceIn(-90.0, 90.0),
                            "shopLng" to longitude.coerceIn(-180.0, 180.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleShopOpenStatus(shop: Shop, openNow: Boolean): Result<Unit> {
        val path = "shops/${shop.id}"
        return try {
            val uid = requireUserId()
            check(shop.ownerId == uid || isAdminUser(auth.currentUser))
            db.collection("shops").document(shop.id).update(
                mapOf(
                    "openNow" to openNow,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetShopApproval(shopId: String, status: ApprovalStatus): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            val uid = requireUserId()
            val shopDoc = db.collection("shops").document(shopId).get().await()
            val shopName = shopDoc.getString("name") ?: shopId
            val ownerId = shopDoc.getString("ownerId") ?: ""

            val batch = db.batch()
            val shopRef = db.collection("shops").document(shopId)
            batch.update(
                shopRef,
                mapOf(
                    "approvalStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val invDocs = db.collection("shop_inventory")
                .whereEqualTo("shopId", shopId)
                .get()
                .await()
            invDocs.documents.forEach { d ->
                batch.update(
                    d.reference,
                    mapOf(
                        "shopApprovalStatus" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            // Promote owner role to SHOP_OWNER upon approval (preserve SUPER_ADMIN)
            if (status == ApprovalStatus.APPROVED && ownerId.isNotBlank() && ownerId != "UNCLAIMED") {
                val ownerDoc = db.collection("users").document(ownerId).get().await()
                val currentRole = ownerDoc.getString("role") ?: UserRole.CUSTOMER.name
                if (ownerDoc.exists() && currentRole != UserRole.SUPER_ADMIN.name && currentRole != UserRole.SHOP_OWNER.name) {
                    batch.update(
                        ownerDoc.reference,
                        mapOf(
                            "role" to UserRole.SHOP_OWNER.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            // Immutable audit log
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorId" to uid,
                    "actorEmail" to (auth.currentUser?.email ?: "").take(160),
                    "action" to if (status == ApprovalStatus.APPROVED) "SHOP_APPROVED" else "SHOP_REJECTED",
                    "targetType" to "SHOP",
                    "targetId" to shopId,
                    "summary" to "${status.label} shop '$shopName'".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShop(shop: Shop): Result<Unit> {
        val path = "shops/${shop.id}"
        return try {
            val uid = requireUserId()
            check(shop.ownerId == uid || isAdminUser(auth.currentUser))
            val invDocs = db.collection("shop_inventory")
                .whereEqualTo("shopId", shop.id)
                .whereEqualTo("shopOwnerId", shop.ownerId)
                .get()
                .await()
            val batch = db.batch()
            invDocs.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("shops").document(shop.id))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PRODUCTS & INVENTORY ---

    fun observePublicCatalogProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection("products")
                .whereEqualTo("catalogPublic", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.normalizedName }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeApprovedInventory(): Flow<List<ShopInventory>> = flow {
        val uid = requireUserId()
        val path = "shop_inventory"
        emitAll(
            db.collection("shop_inventory")
                .whereEqualTo("shopApprovalStatus", ApprovalStatus.APPROVED.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopInventory::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeOwnerInventory(ownerId: String): Flow<List<ShopInventory>> = flow {
        val path = "shop_inventory"
        emitAll(
            db.collection("shop_inventory")
                .whereEqualTo("shopOwnerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopInventory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastUpdated?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, ownerId)
                    throw error
                }
        )
    }

    fun observeAllInventoryForAdmin(): Flow<List<ShopInventory>> = flow {
        val uid = requireUserId()
        val path = "shop_inventory"
        emitAll(
            db.collection("shop_inventory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopInventory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastUpdated?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeOwnerInventoryHistory(ownerId: String): Flow<List<InventoryHistory>> = flow {
        val path = "inventory_history"
        emitAll(
            db.collection("inventory_history")
                .whereEqualTo("shopOwnerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(InventoryHistory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, ownerId)
                    throw error
                }
        )
    }

    fun observeAllInventoryHistoryForAdmin(): Flow<List<InventoryHistory>> = flow {
        val uid = requireUserId()
        val path = "inventory_history"
        emitAll(
            db.collection("inventory_history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(InventoryHistory::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .take(100)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addProductToShopInventory(
        shop: Shop,
        existingProduct: Product?,
        productName: String,
        brand: String,
        categoryName: String,
        unit: String,
        aliasesCsv: String,
        price: Double,
        quantity: Long,
        status: AvailabilityStatus
    ): Result<Unit> {
        var path = "shop_inventory"
        return try {
            val uid = requireUserId()
            check(shop.ownerId == uid) { "Only the shop owner can add inventory." }
            require(price >= 0.0) { "Price cannot be negative." }
            require(quantity >= 0L) { "Quantity cannot be negative." }

            val cleanName = (existingProduct?.name ?: productName).trim().take(120)
            require(cleanName.length >= 2) { "Product name must be at least 2 characters." }
            val cleanBrand = (existingProduct?.brand ?: brand).trim().take(80)
            val cleanCategory = (existingProduct?.categoryName ?: categoryName).trim().ifBlank { "General" }.take(60)
            val cleanUnit = (existingProduct?.unit ?: unit).trim().take(40)
            val aliasList = (existingProduct?.aliases ?: aliasesCsv.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct())
                .take(10)

            val productId = if (existingProduct != null && existingProduct.id.isNotBlank()) {
                existingProduct.id
            } else {
                val prodRef = db.collection("products").document()
                val catSlug = cleanCategory.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "general" }
                prodRef.set(
                    mapOf(
                        "name" to cleanName,
                        "normalizedName" to ProductSearchEngine.normalize(cleanName).take(120),
                        "brand" to cleanBrand,
                        "categoryId" to catSlug.take(80),
                        "categoryName" to cleanCategory,
                        "unit" to cleanUnit,
                        "aliases" to aliasList,
                        "catalogPublic" to true,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                prodRef.id
            }

            // Re-read authoritative shop approvalStatus to match security rules
            val freshShop = db.collection("shops").document(shop.id).get().await()
            val approvalStatus = freshShop.getString("approvalStatus") ?: shop.approvalStatus
            val currentCount = freshShop.getLong("activeProductCount") ?: shop.activeProductCount

            val invRef = db.collection("shop_inventory").document()
            path = invRef.path
            invRef.set(
                mapOf(
                    "shopId" to shop.id,
                    "shopOwnerId" to uid,
                    "shopName" to shop.name.take(100),
                    "shopCategoryId" to shop.categoryId.take(80),
                    "shopLat" to shop.latitude,
                    "shopLng" to shop.longitude,
                    "shopApprovalStatus" to approvalStatus,
                    "productId" to productId,
                    "productName" to cleanName,
                    "brand" to cleanBrand,
                    "productCategoryName" to cleanCategory,
                    "unit" to cleanUnit,
                    "aliases" to aliasList,
                    "price" to price,
                    "quantity" to quantity,
                    "availabilityStatus" to status.name,
                    "lastUpdated" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Increment activeProductCount on shop
            db.collection("shops").document(shop.id).update(
                mapOf(
                    "activeProductCount" to (currentCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Log initial history entry
            db.collection("inventory_history").document().set(
                mapOf(
                    "inventoryId" to invRef.id,
                    "shopId" to shop.id,
                    "shopOwnerId" to uid,
                    "productId" to productId,
                    "productName" to cleanName,
                    "previousPrice" to 0.0,
                    "newPrice" to price,
                    "previousQuantity" to 0L,
                    "newQuantity" to quantity,
                    "previousStatus" to AvailabilityStatus.OUT_OF_STOCK.name,
                    "newStatus" to status.name,
                    "changedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInventoryItem(
        item: ShopInventory,
        newPrice: Double,
        newQuantity: Long,
        newStatus: AvailabilityStatus
    ): Result<Unit> {
        val path = "shop_inventory/${item.id}"
        return try {
            val uid = requireUserId()
            require(newPrice >= 0.0 && newQuantity >= 0L) { "Price and quantity must be 0 or higher." }

            db.collection("shop_inventory").document(item.id).update(
                mapOf(
                    "price" to newPrice,
                    "quantity" to newQuantity,
                    "availabilityStatus" to newStatus.name,
                    "lastUpdated" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("inventory_history").document().set(
                mapOf(
                    "inventoryId" to item.id,
                    "shopId" to item.shopId,
                    "shopOwnerId" to item.shopOwnerId,
                    "productId" to item.productId,
                    "productName" to item.productName,
                    "previousPrice" to item.price,
                    "newPrice" to newPrice,
                    "previousQuantity" to item.quantity,
                    "newQuantity" to newQuantity,
                    "previousStatus" to item.availabilityStatus,
                    "newStatus" to newStatus.name,
                    "changedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffUpdatePriceOnly(item: ShopInventory, newPrice: Double): Result<Unit> {
        val path = "shop_inventory/${item.id}"
        return try {
            val uid = requireUserId()
            require(newPrice >= 0.0) { "Price must be 0 or higher." }
            db.collection("shop_inventory").document(item.id).update(
                mapOf(
                    "price" to newPrice,
                    "lastUpdated" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("inventory_history").document().set(
                mapOf(
                    "inventoryId" to item.id,
                    "shopId" to item.shopId,
                    "shopOwnerId" to item.shopOwnerId,
                    "productId" to item.productId,
                    "productName" to item.productName,
                    "previousPrice" to item.price,
                    "newPrice" to newPrice,
                    "previousQuantity" to item.quantity,
                    "newQuantity" to item.quantity,
                    "previousStatus" to item.availabilityStatus,
                    "newStatus" to item.availabilityStatus,
                    "changedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffToggleShopOpen(shopId: String, openNow: Boolean): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).update(
                mapOf(
                    "openNow" to openNow,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(item: ShopInventory): Result<Unit> {
        val path = "shop_inventory/${item.id}"
        return try {
            val uid = requireUserId()
            check(item.shopOwnerId == uid || isAdminUser(auth.currentUser))
            db.collection("shop_inventory").document(item.id).delete().await()

            val shopDoc = db.collection("shops").document(item.shopId).get().await()
            val count = (shopDoc.getLong("activeProductCount") ?: 1L)
            if (count > 0L) {
                db.collection("shops").document(item.shopId).update(
                    mapOf(
                        "activeProductCount" to (count - 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- REVIEWS ---

    fun observeShopReviews(shopId: String): Flow<List<Review>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection("reviews")
                .whereEqualTo("shopId", shopId)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllPublicReviews(): Flow<List<Review>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection("reviews")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap -> snap.toObjects(Review::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun submitReview(shopId: String, rating: Int, comment: String): Result<Unit> {
        var path = "reviews"
        return try {
            val uid = requireUserId()
            val userName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Customer"
            require(rating in 1..5) { "Rating must be between 1 and 5." }
            val docRef = db.collection("reviews").document("${shopId}_$uid")
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "rating" to rating.toLong(),
                        "comment" to comment.trim().take(500),
                        "userName" to userName.take(80),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "shopId" to shopId,
                        "userId" to uid,
                        "userName" to userName.take(80),
                        "rating" to rating.toLong(),
                        "comment" to comment.trim().take(500),
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- FAVORITES & SEARCH TELEMETRY ---

    fun observeFavorites(userId: String): Flow<List<FavoriteShop>> = flow {
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snap -> snap.toObjects(FavoriteShop::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun toggleFavorite(shop: Shop, isCurrentlyFavorite: Boolean): Result<Unit> {
        var path = "users/unknown/favorites/${shop.id}"
        return try {
            val uid = requireUserId()
            path = "users/$uid/favorites/${shop.id}"
            val ref = db.collection("users").document(uid).collection("favorites").document(shop.id)
            if (isCurrentlyFavorite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "shopId" to shop.id,
                        "shopName" to shop.name.take(100),
                        "categoryName" to shop.categoryName.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSearchHistory(userId: String): Flow<List<SearchHistoryEntry>> = flow {
        val path = "users/$userId/search_history"
        emitAll(
            db.collection("users").document(userId).collection("search_history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SearchHistoryEntry::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .take(15)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMerchantSearchLogs(): Flow<List<SearchLog>> = flow {
        val uid = requireUserId()
        val path = "search_logs"
        emitAll(
            db.collection("search_logs")
                .whereEqualTo("sharedWithMerchants", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SearchLog::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .take(50)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun recordSearchQuery(queryText: String, radiusKm: Int, resultCount: Int): Result<Unit> {
        val clean = queryText.trim().take(100)
        if (clean.length < 2) return Result.success(Unit)
        var path = "search_logs"
        return try {
            val uid = requireUserId()
            val safeRadius = if (radiusKm in RADIUS_OPTIONS) radiusKm.toLong() else 5L
            db.collection("users").document(uid).collection("search_history").document().set(
                mapOf(
                    "queryText" to clean,
                    "radiusKm" to safeRadius,
                    "resultCount" to resultCount.toLong().coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val logRef = db.collection("search_logs").document()
            path = logRef.path
            logRef.set(
                mapOf(
                    "queryText" to clean,
                    "normalizedQuery" to ProductSearchEngine.normalize(clean).take(100).ifBlank { clean.lowercase() },
                    "radiusKm" to safeRadius,
                    "resultCount" to resultCount.toLong().coerceAtLeast(0L),
                    "userId" to uid,
                    "sharedWithMerchants" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN: USERS ---

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun adminUpdateUser(userId: String, role: UserRole, suspended: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(userId),
                mapOf(
                    "role" to role.name,
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorId" to actorUid,
                    "actorEmail" to (auth.currentUser?.email ?: "").take(160),
                    "action" to "USER_UPDATED",
                    "targetType" to "USER",
                    "targetId" to userId,
                    "summary" to "Set role=${role.name}, suspended=$suspended".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
