package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.model.ConversationEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.ListingEntity
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.ReportEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SellerTransactionEntity
import com.example.data.model.UserProfileEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val storeName: String = "",
    val phoneEt: String = "",
    val email: String = "",
    val avatarUri: String = "",
    val businessAccount: Boolean = true,
    val signupMethod: String = "google",
    val verified: Boolean = false,
    val verificationStatus: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): UserProfileEntity = UserProfileEntity(
        id = userId.ifBlank { id },
        displayName = displayName.ifBlank { "Mella User" },
        storeName = storeName.ifBlank { displayName.ifBlank { "My Store" } },
        phoneEt = phoneEt,
        avatarUri = avatarUri,
        isBusinessAccount = businessAccount,
        isVerified = verified,
        verificationStatus = verificationStatus,
        accountRole = "seller"
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerVerified: Boolean = false,
    val categoryKey: String = "products",
    val titleEn: String = "",
    val titleAm: String = "",
    val descriptionEn: String = "",
    val descriptionAm: String = "",
    val priceEtb: Long = 0L,
    val priceUnitEn: String = "",
    val priceUnitAm: String = "",
    val conditionKey: String = "new",
    val cityEn: String = "Addis Ababa",
    val cityAm: String = "አዲስ አበባ",
    val subCityEn: String = "Bole",
    val subCityAm: String = "ቦሌ",
    val approxLat: Double = 9.0,
    val approxLng: Double = 38.78,
    val locationSource: String = "manual",
    val photoKey: String = "coffee",
    val phoneEt: String = "",
    val ratingAvg: Double = 5.0,
    val reviewCount: Long = 0L,
    val promoted: Boolean = false,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(currentUserId: String): ListingEntity = ListingEntity(
        id = id,
        ownerId = ownerId,
        ownerName = ownerName,
        ownerVerified = ownerVerified,
        categoryKey = categoryKey,
        titleEn = titleEn,
        titleAm = titleAm.ifBlank { titleEn },
        descriptionEn = descriptionEn,
        descriptionAm = descriptionAm.ifBlank { descriptionEn },
        priceEtb = priceEtb,
        priceUnitEn = priceUnitEn,
        priceUnitAm = priceUnitAm,
        conditionKey = conditionKey,
        cityEn = cityEn,
        cityAm = cityAm.ifBlank { cityEn },
        subCityEn = subCityEn,
        subCityAm = subCityAm.ifBlank { subCityEn },
        approxLat = approxLat,
        approxLng = approxLng,
        locationSource = locationSource,
        photoKey = photoKey.ifBlank { "coffee" },
        phoneEt = phoneEt,
        ratingAvg = ratingAvg.toFloat().coerceIn(0f, 5f),
        reviewCount = reviewCount.toInt().coerceAtLeast(0),
        isPromoted = promoted,
        isUserOwned = ownerId == currentUserId,
        status = status.ifBlank { "active" },
        createdAt = (createdAt ?: updatedAt)?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreFavorite(
    @DocumentId val id: String = "",
    val listingId: String = "",
    @ServerTimestamp val savedAt: Timestamp? = null
) {
    fun toEntity(): FavoriteEntity = FavoriteEntity(
        listingId = listingId.ifBlank { id },
        savedAt = savedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreConversation(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val buyerId: String = "",
    val sellerId: String = "",
    val participantIds: List<String> = emptyList(),
    val peerName: String = "",
    val peerVerified: Boolean = false,
    val lastMessage: String = "",
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): ConversationEntity = ConversationEntity(
        id = id,
        listingId = listingId,
        listingTitle = listingTitle,
        peerName = peerName.ifBlank { "Mella Seller" },
        peerVerified = peerVerified,
        lastMessage = lastMessage,
        unreadCount = unreadCount.toInt().coerceAtLeast(0),
        updatedAt = (updatedAt ?: createdAt)?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantIds: List<String> = emptyList(),
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(currentUserId: String): MessageEntity = MessageEntity(
        id = id,
        conversationId = conversationId,
        isMine = senderId == currentUserId,
        senderName = senderName,
        body = body,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreReview(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): ReviewEntity = ReviewEntity(
        id = id,
        listingId = listingId,
        authorName = authorName,
        rating = rating.toInt().coerceIn(1, 5),
        comment = comment,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val buyerName: String = "",
    val amountEtb: Long = 0L,
    val dateLabel: String = "",
    val success: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): SellerTransactionEntity = SellerTransactionEntity(
        id = id,
        title = title,
        buyerName = buyerName,
        amountEtb = amountEtb,
        dateLabel = dateLabel,
        isSuccess = success,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleEn: String = "",
    val titleAm: String = "",
    val bodyEn: String = "",
    val bodyAm: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): NotificationEntity = NotificationEntity(
        id = id,
        titleEn = titleEn,
        titleAm = titleAm.ifBlank { titleEn },
        bodyEn = bodyEn,
        bodyAm = bodyAm.ifBlank { bodyEn },
        isRead = read,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreReport(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val reason: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): ReportEntity = ReportEntity(
        id = id,
        listingId = listingId,
        listingTitle = listingTitle,
        reason = reason,
        reporterName = reporterName,
        status = status,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}
