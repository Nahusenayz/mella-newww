package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ConversationEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.ListingEntity
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.ReportEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SellerTransactionEntity
import com.example.data.model.UserProfileEntity

@Database(
    entities = [
        ListingEntity::class,
        FavoriteEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        ReviewEntity::class,
        ReportEntity::class,
        SellerTransactionEntity::class,
        NotificationEntity::class,
        UserProfileEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MellaDatabase : RoomDatabase() {
    abstract fun mellaDao(): MellaDao

    companion object {
        @Volatile
        private var INSTANCE: MellaDatabase? = null

        fun getInstance(context: Context): MellaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MellaDatabase::class.java,
                    "mella_marketplace.db"
                ).fallbackToDestructiveMigration(true)
                    .build().also { INSTANCE = it }
            }
    }
}
