package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.ConversationEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.ListingCategory
import com.example.data.model.ListingEntity
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.ReportEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SellerTransactionEntity
import com.example.data.model.UserProfileEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Real-time Firebase Firestore data layer using the provisioned named database
 * from R.string.firestore_database_id. Every query strictly aligns with firestore.rules.
 */
class MellaFirestoreDataSource(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.handleStreamError(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val fsError = error.unwrapFirestoreError()
            if (fsError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(fsError ?: error, op, path)
            }
            throw error
        }

    // --- Real-time Marketplace Listings (active public + seller's own including paused) ---
    fun observeListings(currentUserId: String): Flow<List<ListingEntity>> {
        val activeFlow = db.collection("listings")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap ->
                snap.toObjects(FirestoreListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(currentUserId) }
            }
            .handleStreamError(OperationType.LIST, "listings?status=active", currentUserId)

        val mineFlow = db.collection("listings")
            .whereEqualTo("ownerId", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FirestoreListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(currentUserId) }
            }
            .handleStreamError(OperationType.LIST, "listings?ownerId=$currentUserId", currentUserId)

        return combine(activeFlow, mineFlow) { active, mine ->
            val merged = linkedMapOf<String, ListingEntity>()
            active.forEach { merged[it.id] = it }
            mine.forEach { merged[it.id] = it }
            merged.values.sortedByDescending { it.createdAt }
        }
    }

    fun observeProfile(currentUserId: String): Flow<UserProfileEntity?> =
        db.collection("users").document(currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObject(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toEntity()
            }
            .handleStreamError(OperationType.GET, "users/$currentUserId", currentUserId)

    fun observeFavorites(currentUserId: String): Flow<List<FavoriteEntity>> =
        db.collection("users").document(currentUserId).collection("favorites")
            .snapshots()
            .map { snap ->
                snap.toObjects(FirestoreFavorite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
            }
            .handleStreamError(OperationType.LIST, "users/$currentUserId/favorites", currentUserId)

    fun observeTransactions(currentUserId: String): Flow<List<SellerTransactionEntity>> =
        db.collection("users").document(currentUserId).collection("transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(FirestoreTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "users/$currentUserId/transactions", currentUserId)

    fun observeNotifications(currentUserId: String): Flow<List<NotificationEntity>> =
        db.collection("users").document(currentUserId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(FirestoreNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "users/$currentUserId/notifications", currentUserId)

    fun observeConversations(currentUserId: String): Flow<List<ConversationEntity>> =
        db.collection("conversations")
            .whereArrayContains("participantIds", currentUserId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FirestoreConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.updatedAt }
            }
            .handleStreamError(OperationType.LIST, "conversations", currentUserId)

    fun observeMessages(conversationId: String, currentUserId: String): Flow<List<MessageEntity>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity(currentUserId) }
                        .sortedBy { it.createdAt }
                }
                .handleStreamError(OperationType.LIST, path, currentUserId)
        )
    }

    fun observeReviews(listingId: String, currentUserId: String): Flow<List<ReviewEntity>> =
        db.collection("reviews")
            .whereEqualTo("listingId", listingId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FirestoreReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity() }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "reviews?listingId=$listingId", currentUserId)

    // --- User Profile Bootstrap ---
    suspend fun ensureUserProfile(
        user: FirebaseUser,
        pendingSignup: PendingSignupData? = null
    ): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            val authEmail = user.email?.trim().orEmpty().take(160)
            val authPhone = user.phoneNumber?.trim().orEmpty().take(30)
            val allowedMethods = setOf("google", "phone", "email", "both")

            if (!snap.exists()) {
                val safeName = pendingSignup?.displayName?.takeIf { it.isNotBlank() }
                    ?: user.displayName?.trim().takeUnless { it.isNullOrBlank() }
                    ?: authPhone.takeIf { it.isNotBlank() }
                    ?: authEmail.substringBefore('@').takeIf { it.isNotBlank() }
                    ?: "Mella User"
                val safeStore = pendingSignup?.storeName?.takeIf { it.isNotBlank() }
                    ?: "$safeName Store"
                val safePhone = pendingSignup?.phoneEt?.takeIf { it.isNotBlank() } ?: authPhone
                val safeEmail = pendingSignup?.email?.takeIf { it.isNotBlank() } ?: authEmail
                val safeMethod = pendingSignup?.signupMethod?.takeIf { it in allowedMethods } ?: "google"
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to safeName.take(80),
                    "storeName" to safeStore.take(80),
                    "phoneEt" to safePhone.take(30),
                    "email" to safeEmail.take(160),
                    "avatarUri" to (user.photoUrl?.toString()?.take(600) ?: ""),
                    "businessAccount" to (pendingSignup?.isBusinessAccount ?: true),
                    "signupMethod" to safeMethod,
                    "verified" to false,
                    "verificationStatus" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (pendingSignup != null) {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "businessAccount" to pendingSignup.isBusinessAccount
                )
                if (pendingSignup.displayName.isNotBlank()) {
                    updates["displayName"] = pendingSignup.displayName.take(80)
                }
                if (pendingSignup.storeName.isNotBlank()) {
                    updates["storeName"] = pendingSignup.storeName.take(80)
                }
                if (pendingSignup.phoneEt.isNotBlank()) {
                    updates["phoneEt"] = pendingSignup.phoneEt.take(30)
                }
                if (pendingSignup.email.isNotBlank()) {
                    updates["email"] = pendingSignup.email.take(160)
                } else if (snap.getString("email").isNullOrBlank() && authEmail.isNotBlank()) {
                    updates["email"] = authEmail
                }
                if (pendingSignup.signupMethod in allowedMethods) {
                    updates["signupMethod"] = pendingSignup.signupMethod
                }
                docRef.update(updates).await()
            } else if (snap.getString("email").isNullOrBlank() && authEmail.isNotBlank()) {
                docRef.update(
                    mapOf(
                        "email" to authEmail,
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

    suspend fun saveProfile(profile: UserProfileEntity): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to profile.displayName.trim().ifBlank { "Mella User" }.take(80),
                        "storeName" to profile.storeName.trim().ifBlank { "My Store" }.take(80),
                        "phoneEt" to profile.phoneEt.take(30),
                        "avatarUri" to profile.avatarUri.take(600),
                        "businessAccount" to profile.isBusinessAccount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to profile.displayName.trim().ifBlank { "Mella User" }.take(80),
                        "storeName" to profile.storeName.trim().ifBlank { "My Store" }.take(80),
                        "phoneEt" to profile.phoneEt.take(30),
                        "avatarUri" to profile.avatarUri.take(600),
                        "businessAccount" to profile.isBusinessAccount,
                        "verified" to false,
                        "verificationStatus" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Favorites ---
    suspend fun toggleFavorite(listingId: String, currentlyFavorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/favorites/$listingId"
        return try {
            val ref = db.collection("users").document(uid).collection("favorites").document(listingId)
            if (currentlyFavorite) {
                ref.delete().await()
            } else {
                ref.set(mapOf("listingId" to listingId, "savedAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Listings CRUD ---
    suspend fun createListing(entity: ListingEntity): Result<Unit> {
        val path = "listings/${entity.id}"
        return try {
            val uid = requireUid()
            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to entity.ownerName.trim().ifBlank { "Mella Seller" }.take(100),
                "ownerVerified" to false,
                "categoryKey" to entity.categoryKey,
                "titleEn" to entity.titleEn.trim().take(120),
                "titleAm" to entity.titleAm.trim().take(120),
                "descriptionEn" to entity.descriptionEn.trim().take(2000),
                "descriptionAm" to entity.descriptionAm.trim().take(2000),
                "priceEtb" to entity.priceEtb.coerceIn(0L, 5_000_000_000L),
                "priceUnitEn" to entity.priceUnitEn.take(40),
                "priceUnitAm" to entity.priceUnitAm.take(40),
                "conditionKey" to entity.conditionKey,
                "cityEn" to entity.cityEn.take(80),
                "cityAm" to entity.cityAm.take(80),
                "subCityEn" to entity.subCityEn.take(80),
                "subCityAm" to entity.subCityAm.take(80),
                "approxLat" to entity.approxLat.coerceIn(-90.0, 90.0),
                "approxLng" to entity.approxLng.coerceIn(-180.0, 180.0),
                "locationSource" to if (entity.locationSource == "gps") "gps" else "manual",
                "photoKey" to if (entity.photoKey.startsWith("http") || entity.photoKey in setOf("coffee", "apartment", "vehicle", "habesha")) entity.photoKey.take(600) else "coffee",
                "phoneEt" to entity.phoneEt.take(30),
                "ratingAvg" to 5.0,
                "reviewCount" to 0L,
                "promoted" to false,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("listings").document(entity.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateListing(entity: ListingEntity): Result<Unit> {
        val path = "listings/${entity.id}"
        return try {
            requireUid()
            val payload = mapOf(
                "ownerName" to entity.ownerName.trim().ifBlank { "Mella Seller" }.take(100),
                "categoryKey" to entity.categoryKey,
                "titleEn" to entity.titleEn.trim().take(120),
                "titleAm" to entity.titleAm.trim().take(120),
                "descriptionEn" to entity.descriptionEn.trim().take(2000),
                "descriptionAm" to entity.descriptionAm.trim().take(2000),
                "priceEtb" to entity.priceEtb.coerceIn(0L, 5_000_000_000L),
                "priceUnitEn" to entity.priceUnitEn.take(40),
                "priceUnitAm" to entity.priceUnitAm.take(40),
                "conditionKey" to entity.conditionKey,
                "cityEn" to entity.cityEn.take(80),
                "cityAm" to entity.cityAm.take(80),
                "subCityEn" to entity.subCityEn.take(80),
                "subCityAm" to entity.subCityAm.take(80),
                "approxLat" to entity.approxLat.coerceIn(-90.0, 90.0),
                "approxLng" to entity.approxLng.coerceIn(-180.0, 180.0),
                "locationSource" to if (entity.locationSource == "gps") "gps" else "manual",
                "photoKey" to if (entity.photoKey.startsWith("http") || entity.photoKey in setOf("coffee", "apartment", "vehicle", "habesha")) entity.photoKey.take(600) else "coffee",
                "phoneEt" to entity.phoneEt.take(30),
                "status" to entity.status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("listings").document(entity.id).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val path = "listings/$listingId"
        return try {
            requireUid()
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Conversations & Messages ---
    suspend fun startOrGetConversation(listing: ListingEntity): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val sellerId = listing.ownerId.ifBlank { uid }
        val participants = listOf(uid, sellerId).distinct().sorted()
        val convId = "conv_${listing.id}_${participants.joinToString("_")}".replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(120)
        val path = "conversations/$convId"
        return try {
            val ref = db.collection("conversations").document(convId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "listingId" to listing.id,
                        "listingTitle" to listing.titleEn.take(140),
                        "buyerId" to uid,
                        "sellerId" to sellerId,
                        "participantIds" to participants,
                        "peerName" to listing.ownerName.take(100),
                        "peerVerified" to listing.ownerVerified,
                        "lastMessage" to "Started conversation",
                        "unreadCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(conversation: ConversationEntity, senderName: String, body: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val convPath = "conversations/${conversation.id}"
        return try {
            val convRef = db.collection("conversations").document(conversation.id)
            val convSnap = convRef.get().await()
            val participants = (convSnap.get("participantIds") as? List<*>)
                ?.filterIsInstance<String>()
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(uid)
            val msgId = "msg_${UUID.randomUUID().toString().take(12)}"
            val cleanBody = body.trim().take(2000)
            convRef.collection("messages").document(msgId).set(
                mapOf(
                    "conversationId" to conversation.id,
                    "senderId" to uid,
                    "senderName" to senderName.take(100),
                    "participantIds" to participants,
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            convRef.update(
                mapOf(
                    "lastMessage" to cleanBody.take(1000),
                    "unreadCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convPath)
            Result.failure(e)
        }
    }

    // --- Reviews ---
    suspend fun addReview(listingId: String, authorName: String, rating: Int, comment: String): Result<Unit> {
        val revId = "rev_${UUID.randomUUID().toString().take(12)}"
        val path = "reviews/$revId"
        return try {
            val uid = requireUid()
            db.collection("reviews").document(revId).set(
                mapOf(
                    "listingId" to listingId,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Mella Buyer" }.take(100),
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "comment" to comment.trim().take(1000),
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

    // --- Reports (triaged exclusively on the separate Web Admin Portal) ---
    suspend fun submitReport(listingId: String, listingTitle: String, reason: String, reporterName: String): Result<Unit> {
        val repId = "rep_${UUID.randomUUID().toString().take(12)}"
        val path = "reports/$repId"
        return try {
            val uid = requireUid()
            db.collection("reports").document(repId).set(
                mapOf(
                    "listingId" to listingId,
                    "listingTitle" to listingTitle.take(140),
                    "reason" to reason.trim().take(1000),
                    "reporterId" to uid,
                    "reporterName" to reporterName.trim().ifBlank { "Mella User" }.take(100),
                    "status" to "pending",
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

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val batch = db.batch()
            ids.forEach { id ->
                val ref = db.collection("users").document(uid).collection("notifications").document(id)
                batch.set(ref, mapOf("read" to true), SetOptions.merge())
            }
            if (ids.isNotEmpty()) batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    // --- Optional initial marketplace seed for empty cloud database (only writes owner-matching docs) ---
    suspend fun seedStarterListingIfEmpty(user: FirebaseUser): Result<Unit> {
        return try {
            val existing = db.collection("listings")
                .whereEqualTo("status", "active")
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return Result.success(Unit)

            val uid = user.uid
            val storeName = (user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Selam") + " Store"
            val starter = listOf(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to storeName.take(100),
                    "ownerVerified" to false,
                    "categoryKey" to ListingCategory.PRODUCTS.key,
                    "titleEn" to "Yirgacheffe Specialty Roast",
                    "titleAm" to "የይርጋጨፌ ልዩ ቡና",
                    "descriptionEn" to "Freshly roasted single-origin Yirgacheffe coffee beans in 500g craft pouches. Floral jasmine aroma and bright citrus finish.",
                    "descriptionAm" to "በዚህ ሳምንት በቦሌ የተቆላ የይርጋጨፌ ነጠላ ምንጭ ቡና።",
                    "priceEtb" to 1450L,
                    "priceUnitEn" to "500g",
                    "priceUnitAm" to "500 ግ",
                    "conditionKey" to "new",
                    "cityEn" to "Addis Ababa",
                    "cityAm" to "አዲስ አበባ",
                    "subCityEn" to "Bole",
                    "subCityAm" to "ቦሌ",
                    "approxLat" to 9.0012,
                    "approxLng" to 38.7912,
                    "locationSource" to "manual",
                    "photoKey" to "coffee",
                    "phoneEt" to "+251 911 452 890",
                    "ratingAvg" to 4.9,
                    "reviewCount" to 0L,
                    "promoted" to false,
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to storeName.take(100),
                    "ownerVerified" to false,
                    "categoryKey" to ListingCategory.PROPERTIES.key,
                    "titleEn" to "Sunlit 2BR Apartment",
                    "titleAm" to "ባለ 2 መኝታ ዘመናዊ አፓርታማ",
                    "descriptionEn" to "Bright corner 2-bedroom residence overlooking Entoto hills with balcony and 24/7 security.",
                    "descriptionAm" to "የእንጦጦ ተራሮችን የሚመለከት ብሩህ ባለ 2 መኝታ አፓርታማ።",
                    "priceEtb" to 68000L,
                    "priceUnitEn" to "/ month",
                    "priceUnitAm" to "/ በወር",
                    "conditionKey" to "like_new",
                    "cityEn" to "Addis Ababa",
                    "cityAm" to "አዲስ አበባ",
                    "subCityEn" to "Bole",
                    "subCityAm" to "ቦሌ",
                    "approxLat" to 9.0068,
                    "approxLng" to 38.7745,
                    "locationSource" to "manual",
                    "photoKey" to "apartment",
                    "phoneEt" to "+251 912 884 102",
                    "ratingAvg" to 4.8,
                    "reviewCount" to 0L,
                    "promoted" to false,
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            starter.forEachIndexed { idx, data ->
                db.collection("listings").document("lst_seed_0${idx + 1}").set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "listings")
            Result.failure(e)
        }
    }
}
