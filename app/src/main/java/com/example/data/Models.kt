package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    CUSTOMER,
    SHOP_OWNER,
    SHOP_STAFF,
    SUPER_ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class OwnershipStatus(val label: String) {
    CLAIMED("Claimed"),
    UNCLAIMED("Unclaimed");

    companion object {
        fun fromRaw(raw: String?): OwnershipStatus =
            entries.firstOrNull { it.name == raw } ?: CLAIMED
    }
}

enum class SuggestionStatus(val label: String) {
    PENDING("Pending Review"),
    MORE_INFO_REQUESTED("More Info Needed"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): SuggestionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ClaimStatus(val label: String) {
    PENDING("Pending Verification"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ClaimStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class InviteStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REVOKED("Revoked");

    companion object {
        fun fromRaw(raw: String?): InviteStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AvailabilityStatus(val label: String) {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock");

    companion object {
        fun fromRaw(raw: String?): AvailabilityStatus =
            entries.firstOrNull { it.name == raw } ?: OUT_OF_STOCK
    }
}

enum class ProductSortOption(val label: String) {
    NEAREST("Nearest Shop"),
    LOWEST_PRICE("Lowest Price"),
    RECENTLY_UPDATED("Recently Updated")
}

val RADIUS_OPTIONS = listOf(1, 3, 5, 10, 20)

const val BOOTSTRAP_SUPER_ADMIN_EMAIL = "bjathushan04@gmail.com"

data class CategoryDisplay(
    val id: String,
    val name: String,
    val iconKey: String,
    val sortOrder: Int
)

val BUILT_IN_SHOP_CATEGORIES = listOf(
    CategoryDisplay("restaurants_cafes", "Restaurants & Cafes", "restaurant", 1),
    CategoryDisplay("grocery_local", "Grocery & Local Shops", "grocery", 2),
    CategoryDisplay("textiles_clothing", "Textiles & Clothing", "clothing", 3),
    CategoryDisplay("pharmacies", "Pharmacies", "pharmacy", 4),
    CategoryDisplay("hardware_construction", "Hardware & Construction", "hardware", 5),
    CategoryDisplay("mobile_electronics", "Mobile & Electronics", "electronics", 6),
    CategoryDisplay("supermarkets", "Supermarkets", "supermarket", 7),
    CategoryDisplay("bakeries", "Bakeries", "bakery", 8),
    CategoryDisplay("bookshops_stationery", "Bookshops & Stationery", "bookshop", 9),
    CategoryDisplay("beauty_personal_care", "Beauty & Personal Care", "beauty", 10),
    CategoryDisplay("automobile_spare_parts", "Automobile & Spare Parts", "auto", 11),
    CategoryDisplay("home_furniture", "Home & Furniture", "furniture", 12)
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val savedLocationName: String = "",
    val savedLat: Double = 0.0,
    val savedLng: Double = 0.0,
    val preferredRadiusKm: Long = 5L,
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val iconKey: String = "store",
    val sortOrder: Long = 100L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownershipStatus: String = OwnershipStatus.CLAIMED.name,
    val suggestedBy: String = "",
    val name: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val address: String = "",
    val phone: String = "",
    val contactEmail: String = "",
    val description: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val openingHours: String = "09:00 - 20:00",
    val openNow: Boolean = true,
    val logoUri: String = "",
    val coverPhotoUri: String = "",
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val ratingAvg: Double = 0.0,
    val ratingCount: Long = 0L,
    val activeProductCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopSuggestion(
    @DocumentId val id: String = "",
    val submittedBy: String = "",
    val submittedByName: String = "",
    val name: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val address: String = "",
    val phone: String = "",
    val notes: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = SuggestionStatus.PENDING.name,
    val adminNote: String = "",
    val createdShopId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OwnershipClaim(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val claimantId: String = "",
    val claimantName: String = "",
    val claimantEmail: String = "",
    val businessRole: String = "",
    val verificationPhone: String = "",
    val verificationEmail: String = "",
    val evidenceNotes: String = "",
    val evidencePhotoUri: String = "",
    val status: String = ClaimStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopInvite(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val ownerId: String = "",
    val staffEmail: String = "",
    val canEditInventory: Boolean = true,
    val canUpdatePrices: Boolean = true,
    val canToggleOpen: Boolean = true,
    val status: String = InviteStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopStaff(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val ownerId: String = "",
    val inviteId: String = "",
    val staffUid: String = "",
    val staffEmail: String = "",
    val staffName: String = "",
    val canEditInventory: Boolean = true,
    val canUpdatePrices: Boolean = true,
    val canToggleOpen: Boolean = true,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val normalizedName: String = "",
    val brand: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val unit: String = "",
    val aliases: List<String> = emptyList(),
    val catalogPublic: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopInventory(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopOwnerId: String = "",
    val shopName: String = "",
    val shopCategoryId: String = "",
    val shopLat: Double = 0.0,
    val shopLng: Double = 0.0,
    val shopApprovalStatus: String = ApprovalStatus.PENDING.name,
    val productId: String = "",
    val productName: String = "",
    val brand: String = "",
    val productCategoryName: String = "",
    val unit: String = "",
    val aliases: List<String> = emptyList(),
    val price: Double = 0.0,
    val quantity: Long = 0L,
    val availabilityStatus: String = AvailabilityStatus.IN_STOCK.name,
    @ServerTimestamp val lastUpdated: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryHistory(
    @DocumentId val id: String = "",
    val inventoryId: String = "",
    val shopId: String = "",
    val shopOwnerId: String = "",
    val productId: String = "",
    val productName: String = "",
    val previousPrice: Double = 0.0,
    val newPrice: Double = 0.0,
    val previousQuantity: Long = 0L,
    val newQuantity: Long = 0L,
    val previousStatus: String = AvailabilityStatus.IN_STOCK.name,
    val newStatus: String = AvailabilityStatus.IN_STOCK.name,
    val changedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteShop(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val categoryName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SearchHistoryEntry(
    @DocumentId val id: String = "",
    val queryText: String = "",
    val radiusKm: Long = 5L,
    val resultCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SearchLog(
    @DocumentId val id: String = "",
    val queryText: String = "",
    val normalizedQuery: String = "",
    val radiusKm: Long = 5L,
    val resultCount: Long = 0L,
    val userId: String = "",
    val sharedWithMerchants: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ShopWithDistance(
    val shop: Shop,
    val distanceKm: Double,
    val bearingDeg: Double,
    val inStockCount: Int,
    val matchingProductCount: Int = 0,
    val computedRating: Double = shop.ratingAvg,
    val computedReviewCount: Int = shop.ratingCount.toInt()
)

data class InventorySearchResult(
    val inventory: ShopInventory,
    val distanceKm: Double,
    val matchScore: Int,
    val shopOpenNow: Boolean = true
)

data class GeoLocationState(
    val latitude: Double = 6.9271,
    val longitude: Double = 79.8612,
    val label: String = "Colombo (Set GPS)",
    val isLiveGps: Boolean = false
)
