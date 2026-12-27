package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

/**
 * Companion repository for RBAC workflows:
 * - Community Shop Suggestions (separate from verified shops; approved -> UNCLAIMED listing)
 * - Shop Ownership Claims (deterministic ID preventing duplicate claims; admin approval transfers ownership)
 * - Shop Staff Invitations & Active Staff Assignments (email-verified accept + granular permissions)
 * - Immutable Administrative Audit Logs
 */
class RbacRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) return
        val toLog = fsErr ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }

    // --- COMMUNITY SHOP SUGGESTIONS ---

    fun observeMySuggestions(userId: String): Flow<List<ShopSuggestion>> = flow {
        val path = "shop_suggestions"
        emitAll(
            db.collection(path)
                .whereEqualTo("submittedBy", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopSuggestion::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAllSuggestionsForAdmin(): Flow<List<ShopSuggestion>> = flow {
        val uid = requireUserId()
        val path = "shop_suggestions"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopSuggestion::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun submitShopSuggestion(
        name: String,
        categoryId: String,
        categoryName: String,
        address: String,
        phone: String,
        notes: String,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        var path = "shop_suggestions"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanAddress = address.trim().take(250)
            require(cleanName.length >= 2 && cleanAddress.length >= 3) { "Enter valid shop name and address." }

            val docRef = db.collection(path).document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "submittedBy" to uid,
                "submittedByName" to (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Customer").take(80),
                "name" to cleanName,
                "categoryId" to categoryId.trim().take(80),
                "categoryName" to categoryName.trim().take(60),
                "address" to cleanAddress,
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "status" to SuggestionStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) payload["phone"] = phone.trim().take(30)
            if (notes.isNotBlank()) payload["notes"] = notes.trim().take(500)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resubmitSuggestion(
        suggestionId: String,
        name: String,
        categoryId: String,
        categoryName: String,
        address: String,
        phone: String,
        notes: String,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        val path = "shop_suggestions/$suggestionId"
        return try {
            requireUserId()
            db.collection("shop_suggestions").document(suggestionId).update(
                mapOf(
                    "name" to name.trim().take(100),
                    "categoryId" to categoryId.trim().take(80),
                    "categoryName" to categoryName.trim().take(60),
                    "address" to address.trim().take(250),
                    "phone" to phone.trim().take(30),
                    "notes" to notes.trim().take(500),
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "status" to SuggestionStatus.PENDING.name,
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

    /**
     * Approving a suggestion creates a PUBLIC, UNCLAIMED shop listing.
     * The customer who suggested it does NOT automatically receive ownership.
     */
    suspend fun adminModerateSuggestion(
        suggestion: ShopSuggestion,
        newStatus: SuggestionStatus,
        adminNote: String
    ): Result<Unit> {
        val path = "shop_suggestions/${suggestion.id}"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val sugRef = db.collection("shop_suggestions").document(suggestion.id)

            if (newStatus == SuggestionStatus.APPROVED) {
                val newShopRef = db.collection("shops").document()
                val shopPayload = mutableMapOf<String, Any>(
                    "ownerId" to "UNCLAIMED",
                    "ownershipStatus" to OwnershipStatus.UNCLAIMED.name,
                    "suggestedBy" to suggestion.submittedBy,
                    "name" to suggestion.name.take(100),
                    "categoryId" to suggestion.categoryId.take(80),
                    "categoryName" to suggestion.categoryName.take(60),
                    "address" to suggestion.address.take(250),
                    "latitude" to suggestion.latitude,
                    "longitude" to suggestion.longitude,
                    "openingHours" to "09:00 - 20:00",
                    "openNow" to true,
                    "approvalStatus" to ApprovalStatus.APPROVED.name,
                    "ratingAvg" to 0.0,
                    "ratingCount" to 0L,
                    "activeProductCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (suggestion.phone.isNotBlank()) shopPayload["phone"] = suggestion.phone.take(30)
                if (suggestion.notes.isNotBlank()) shopPayload["description"] = suggestion.notes.take(500)
                batch.set(newShopRef, shopPayload)

                batch.update(
                    sugRef,
                    mapOf(
                        "status" to SuggestionStatus.APPROVED.name,
                        "adminNote" to adminNote.trim().take(500),
                        "createdShopId" to newShopRef.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("audit_logs").document(),
                    mapOf(
                        "actorId" to uid,
                        "actorEmail" to (auth.currentUser?.email ?: "").take(160),
                        "action" to "SUGGESTION_APPROVED_UNCLAIMED",
                        "targetType" to "SUGGESTION",
                        "targetId" to suggestion.id,
                        "summary" to "Approved '${suggestion.name}' as UNCLAIMED shop ${newShopRef.id}".take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    sugRef,
                    mapOf(
                        "status" to newStatus.name,
                        "adminNote" to adminNote.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("audit_logs").document(),
                    mapOf(
                        "actorId" to uid,
                        "actorEmail" to (auth.currentUser?.email ?: "").take(160),
                        "action" to "SUGGESTION_${newStatus.name}",
                        "targetType" to "SUGGESTION",
                        "targetId" to suggestion.id,
                        "summary" to "${newStatus.label} suggestion '${suggestion.name}'".take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- OWNERSHIP CLAIMS ---

    fun observeMyClaims(userId: String): Flow<List<OwnershipClaim>> = flow {
        val path = "ownership_claims"
        emitAll(
            db.collection(path)
                .whereEqualTo("claimantId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OwnershipClaim::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAllClaimsForAdmin(): Flow<List<OwnershipClaim>> = flow {
        val uid = requireUserId()
        val path = "ownership_claims"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OwnershipClaim::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun submitOwnershipClaim(
        shop: Shop,
        businessRole: String,
        verificationPhone: String,
        verificationEmail: String,
        evidenceNotes: String,
        evidencePhotoUri: String
    ): Result<Unit> {
        var path = "ownership_claims"
        return try {
            val uid = requireUserId()
            require(shop.ownershipStatus == OwnershipStatus.UNCLAIMED.name) {
                "This shop is already claimed."
            }
            require(businessRole.trim().length >= 2) { "Enter your role in this business." }
            require(verificationPhone.trim().length >= 5) { "Enter a verification phone number." }
            require(evidenceNotes.trim().length >= 5) { "Provide brief proof of ownership." }

            // Deterministic ID prevents duplicate claims from the same user
            val claimId = "${shop.id}_$uid"
            path = "ownership_claims/$claimId"
            val docRef = db.collection("ownership_claims").document(claimId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("You already submitted a claim for this shop."))
            }
            val payload = mutableMapOf<String, Any>(
                "shopId" to shop.id,
                "shopName" to shop.name.take(100),
                "claimantId" to uid,
                "claimantName" to (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Owner").take(80),
                "businessRole" to businessRole.trim().take(80),
                "verificationPhone" to verificationPhone.trim().take(30),
                "evidenceNotes" to evidenceNotes.trim().take(600),
                "status" to ClaimStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            auth.currentUser?.email?.takeIf { it.isNotBlank() }?.let {
                payload["claimantEmail"] = it.take(160)
            }
            if (verificationEmail.isNotBlank()) payload["verificationEmail"] = verificationEmail.trim().take(160)
            if (evidencePhotoUri.isNotBlank() && evidencePhotoUri.length <= 600) {
                payload["evidencePhotoUri"] = evidencePhotoUri.trim()
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDecideClaim(
        claim: OwnershipClaim,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "ownership_claims/${claim.id}"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val claimRef = db.collection("ownership_claims").document(claim.id)
            batch.update(
                claimRef,
                mapOf(
                    "status" to if (approve) ClaimStatus.APPROVED.name else ClaimStatus.REJECTED.name,
                    "adminNote" to adminNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                // Transfer shop ownership
                batch.update(
                    db.collection("shops").document(claim.shopId),
                    mapOf(
                        "ownerId" to claim.claimantId,
                        "ownershipStatus" to OwnershipStatus.CLAIMED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                // Sync denormalized ownerId on any existing inventory
                val invDocs = db.collection("shop_inventory")
                    .whereEqualTo("shopId", claim.shopId)
                    .get()
                    .await()
                invDocs.documents.forEach { d ->
                    batch.update(
                        d.reference,
                        mapOf(
                            "shopOwnerId" to claim.claimantId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                // Auto-reject any competing pending claims for the same shop
                val otherClaims = db.collection("ownership_claims")
                    .whereEqualTo("shopId", claim.shopId)
                    .get()
                    .await()
                otherClaims.documents.forEach { d ->
                    if (d.id != claim.id && d.getString("status") == ClaimStatus.PENDING.name) {
                        batch.update(
                            d.reference,
                            mapOf(
                                "status" to ClaimStatus.REJECTED.name,
                                "adminNote" to "Another claim was approved for this shop.",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                // Promote claimant to SHOP_OWNER unless SUPER_ADMIN
                val claimantDoc = db.collection("users").document(claim.claimantId).get().await()
                if (claimantDoc.exists() && claimantDoc.getString("role") != UserRole.SUPER_ADMIN.name) {
                    batch.update(
                        claimantDoc.reference,
                        mapOf(
                            "role" to UserRole.SHOP_OWNER.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorId" to uid,
                    "actorEmail" to (auth.currentUser?.email ?: "").take(160),
                    "action" to if (approve) "CLAIM_APPROVED" else "CLAIM_REJECTED",
                    "targetType" to "CLAIM",
                    "targetId" to claim.id,
                    "summary" to "${if (approve) "Approved" else "Rejected"} ownership claim for '${claim.shopName}' by ${claim.claimantName}".take(300),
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

    // --- STAFF INVITES & ACTIVE ASSIGNMENTS ---

    fun observeOwnerInvites(ownerId: String): Flow<List<ShopInvite>> = flow {
        val path = "shop_invites"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap -> snap.toObjects(ShopInvite::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, ownerId)
                    throw error
                }
        )
    }

    fun observeOwnerStaff(ownerId: String): Flow<List<ShopStaff>> = flow {
        val path = "shop_staff"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap -> snap.toObjects(ShopStaff::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, ownerId)
                    throw error
                }
        )
    }

    fun observeMyStaffInvites(verifiedEmail: String): Flow<List<ShopInvite>> = flow {
        val uid = requireUserId()
        val path = "shop_invites"
        if (verifiedEmail.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(path)
                .whereEqualTo("staffEmail", verifiedEmail.lowercase())
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopInvite::class.java, ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == InviteStatus.PENDING.name }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyStaffAssignments(staffUid: String): Flow<List<ShopStaff>> = flow {
        val path = "shop_staff"
        emitAll(
            db.collection(path)
                .whereEqualTo("staffUid", staffUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopStaff::class.java, ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, staffUid)
                    throw error
                }
        )
    }

    suspend fun inviteStaff(
        shop: Shop,
        staffEmail: String,
        canEditInventory: Boolean,
        canUpdatePrices: Boolean,
        canToggleOpen: Boolean
    ): Result<Unit> {
        var path = "shop_invites"
        return try {
            val uid = requireUserId()
            check(shop.ownerId == uid && shop.approvalStatus == ApprovalStatus.APPROVED.name) {
                "Only approved shop owners can invite staff."
            }
            val cleanEmail = staffEmail.trim().lowercase().take(160)
            require(cleanEmail.contains("@") && cleanEmail.length >= 5) { "Enter a valid staff email address." }

            val inviteRef = db.collection("shop_invites").document()
            path = inviteRef.path
            val batch = db.batch()
            batch.set(
                inviteRef,
                mapOf(
                    "shopId" to shop.id,
                    "shopName" to shop.name.take(100),
                    "ownerId" to uid,
                    "staffEmail" to cleanEmail,
                    "canEditInventory" to canEditInventory,
                    "canUpdatePrices" to canUpdatePrices,
                    "canToggleOpen" to canToggleOpen,
                    "status" to InviteStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorId" to uid,
                    "actorEmail" to (auth.currentUser?.email ?: "").take(160),
                    "action" to "STAFF_INVITED",
                    "targetType" to "STAFF",
                    "targetId" to inviteRef.id,
                    "summary" to "Invited $cleanEmail to '${shop.name}'".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptStaffInvite(invite: ShopInvite): Result<Unit> {
        var path = "shop_staff"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email?.lowercase()
                ?: return Result.failure(IllegalStateException("Verified email required."))
            val name = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Staff").take(80)
            val staffDocId = "${invite.shopId}_$uid"
            path = "shop_staff/$staffDocId"

            val batch = db.batch()
            batch.set(
                db.collection("shop_staff").document(staffDocId),
                mapOf(
                    "shopId" to invite.shopId,
                    "shopName" to invite.shopName,
                    "ownerId" to invite.ownerId,
                    "inviteId" to invite.id,
                    "staffUid" to uid,
                    "staffEmail" to email,
                    "staffName" to name,
                    "canEditInventory" to invite.canEditInventory,
                    "canUpdatePrices" to invite.canUpdatePrices,
                    "canToggleOpen" to invite.canToggleOpen,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("shop_invites").document(invite.id),
                mapOf(
                    "status" to InviteStatus.ACCEPTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffPermissions(
        staff: ShopStaff,
        canEditInventory: Boolean,
        canUpdatePrices: Boolean,
        canToggleOpen: Boolean,
        active: Boolean
    ): Result<Unit> {
        val path = "shop_staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("shop_staff").document(staff.id),
                mapOf(
                    "canEditInventory" to canEditInventory,
                    "canUpdatePrices" to canUpdatePrices,
                    "canToggleOpen" to canToggleOpen,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorId" to uid,
                    "actorEmail" to (auth.currentUser?.email ?: "").take(160),
                    "action" to if (active) "STAFF_PERMS_UPDATED" else "STAFF_REVOKED",
                    "targetType" to "STAFF",
                    "targetId" to staff.id,
                    "summary" to "Updated staff ${staff.staffEmail} on '${staff.shopName}' (active=$active)".take(300),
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

    // --- AUDIT LOGS ---

    fun observeAuditLogsForAdmin(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        val path = "audit_logs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .take(150)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }
}
