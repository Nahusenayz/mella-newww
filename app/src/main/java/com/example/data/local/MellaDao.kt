package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ConversationEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.ListingEntity
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.ReportEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SellerTransactionEntity
import com.example.data.model.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MellaDao {
    // Listings
    @Query("SELECT * FROM listings ORDER BY isPromoted DESC, createdAt DESC")
    fun observeListings(): Flow<List<ListingEntity>>

    @Query(
        """
        SELECT * FROM listings
        WHERE status = 'active'
          AND approxLat BETWEEN :minLat AND :maxLat
          AND approxLng BETWEEN :minLng AND :maxLng
        ORDER BY isPromoted DESC, createdAt DESC
        """
    )
    fun observeNearbyListingsInBounds(
        minLat: Double,
        maxLat: Double,
        minLng: Double,
        maxLng: Double
    ): Flow<List<ListingEntity>>

    @Query("SELECT COUNT(*) FROM listings")
    suspend fun countListings(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListings(listings: List<ListingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListing(listing: ListingEntity)

    @Update
    suspend fun updateListing(listing: ListingEntity)

    @Query("UPDATE listings SET isPromoted = :isPromoted WHERE id = :listingId")
    suspend fun setListingPromoted(listingId: String, isPromoted: Boolean)

    @Query("UPDATE listings SET status = :status WHERE id = :listingId")
    suspend fun setListingStatus(listingId: String, status: String)

    @Query("UPDATE listings SET ownerVerified = :verified WHERE id = :listingId")
    suspend fun setListingVerified(listingId: String, verified: Boolean)

    @Query("DELETE FROM listings WHERE id = :listingId")
    suspend fun deleteListing(listingId: String)

    @Query("UPDATE listings SET ratingAvg = :avg, reviewCount = :count WHERE id = :listingId")
    suspend fun updateListingRating(listingId: String, avg: Float, count: Int)

    // Favorites
    @Query("SELECT * FROM favorites ORDER BY savedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE listingId = :listingId")
    suspend fun removeFavorite(listingId: String)

    // Conversations & Messages
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(conversations: List<ConversationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :conversationId")
    suspend fun markConversationRead(conversationId: String)

    // Reviews
    @Query("SELECT * FROM reviews WHERE listingId = :listingId ORDER BY createdAt DESC")
    fun observeReviews(listingId: String): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews")
    suspend fun getReviewsForListingSync(): List<ReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviews(reviews: List<ReviewEntity>)

    // Reports / Moderation
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeReports(): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Query("UPDATE reports SET status = :status WHERE id = :reportId")
    suspend fun updateReportStatus(reportId: String, status: String)

    // Seller transactions
    @Query("SELECT * FROM seller_transactions ORDER BY createdAt DESC")
    fun observeTransactions(): Flow<List<SellerTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<SellerTransactionEntity>)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    // Profile
    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Update
    suspend fun updateProfile(profile: UserProfileEntity)
}
