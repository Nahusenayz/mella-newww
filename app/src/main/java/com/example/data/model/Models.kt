package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "EN"),
    AM("am", "አማ")
}

enum class ListingCategory(
    val key: String,
    val labelEn: String,
    val labelAm: String
) {
    ALL("all", "All", "ሁሉም"),
    PRODUCTS("products", "Products", "ምርቶች"),
    SERVICES("services", "Services", "አገልግሎቶች"),
    PROPERTIES("properties", "Properties", "ንብረቶች"),
    VEHICLES("vehicles", "Vehicles", "ተሽከርካሪዎች"),
    BUSINESSES("businesses", "Businesses", "ንግዶች"),
    JOBS("jobs", "Jobs", "ሥራዎች");

    companion object {
        fun fromKey(key: String): ListingCategory =
            entries.firstOrNull { it.key == key } ?: PRODUCTS
    }
}

enum class ListingCondition(val key: String, val labelEn: String, val labelAm: String) {
    NEW("new", "Brand New", "አዲስ"),
    LIKE_NEW("like_new", "Like New", "እንደ አዲስ"),
    USED("used", "Pre-owned", "ያገለገለ"),
    NA("na", "Service / Offer", "አገልግሎት");

    companion object {
        fun fromKey(key: String): ListingCondition =
            entries.firstOrNull { it.key == key } ?: NEW
    }
}

enum class SortOrder(val key: String, val labelEn: String, val labelAm: String) {
    POPULAR("popular", "Most popular", "በጣም ታዋቂ"),
    NEAREST("nearest", "Nearest", "በቅርብ ያለ"),
    PRICE_LOW("price_low", "Price: Low to High", "ዋጋ፡ ከዝቅተኛ"),
    NEWEST("newest", "Newest", "አዲስ የወጡ")
}

enum class SellerTimeframe(val key: String, val labelEn: String, val labelAm: String) {
    WEEKLY("weekly", "Weekly", "ሳምንታዊ"),
    MONTHLY("monthly", "Monthly", "ወርሃዊ")
}

enum class ReportStatus(val key: String) {
    PENDING("pending"),
    RESOLVED("resolved"),
    DISMISSED("dismissed")
}

data class EthiopianLocation(
    val id: String,
    val cityEn: String,
    val cityAm: String,
    val areaEn: String,
    val areaAm: String,
    val lat: Double,
    val lng: Double
) {
    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.AM) "$areaAm, $cityAm" else "$areaEn, $cityEn"
}

val ETHIOPIAN_LOCATIONS = listOf(
    EthiopianLocation("bole", "Addis Ababa", "አዲስ አበባ", "Bole", "ቦሌ", 8.9974, 38.7867),
    EthiopianLocation("kazanchis", "Addis Ababa", "አዲስ አበባ", "Kazanchis", "ካዛንቺስ", 9.0156, 38.7689),
    EthiopianLocation("piassa", "Addis Ababa", "አዲስ አበባ", "Piassa", "ፒያሳ", 9.0358, 38.7525),
    EthiopianLocation("sarbet", "Addis Ababa", "አዲስ አበባ", "Sarbet", "ሳርቤት", 9.0005, 38.7380),
    EthiopianLocation("old_airport", "Addis Ababa", "አዲስ አበባ", "Old Airport", "ኦልድ ኤርፖርት", 8.9942, 38.7262),
    EthiopianLocation("cmc", "Addis Ababa", "አዲስ አበባ", "CMC", "ሲኤምሲ", 9.0218, 38.8421),
    EthiopianLocation("hawassa", "Hawassa", "ሀዋሳ", "Lakeshore", "ሀይቅ ዳር", 7.0504, 38.4955),
    EthiopianLocation("bahir_dar", "Bahir Dar", "ባሕር ዳር", "Belay Zeleke", "በላይ ዘለቀ", 11.5936, 37.3908),
    EthiopianLocation("adama", "Adama", "አዳማ", "Posta Bet", "ፖስታ ቤት", 8.5414, 39.2689),
    EthiopianLocation("dire_dawa", "Dire Dawa", "ድሬዳዋ", "Kezira", "ቀዚራ", 9.5931, 41.8661)
)

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val ownerName: String,
    val ownerVerified: Boolean,
    val categoryKey: String,
    val titleEn: String,
    val titleAm: String,
    val descriptionEn: String,
    val descriptionAm: String,
    val priceEtb: Long,
    val priceUnitEn: String = "",
    val priceUnitAm: String = "",
    val conditionKey: String = "new",
    val cityEn: String,
    val cityAm: String,
    val subCityEn: String,
    val subCityAm: String,
    val approxLat: Double,
    val approxLng: Double,
    val locationSource: String = "manual", // "gps" or "manual"
    val photoKey: String, // "coffee", "apartment", "vehicle", "habesha", or content:// URI
    val phoneEt: String,
    val ratingAvg: Float = 4.6f,
    val reviewCount: Int = 0,
    val isPromoted: Boolean = false,
    val isUserOwned: Boolean = false,
    val status: String = "active",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val listingId: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val listingTitle: String,
    val peerName: String,
    val peerVerified: Boolean,
    val lastMessage: String,
    val unreadCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val isMine: Boolean,
    val senderName: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val listingTitle: String,
    val reason: String,
    val reporterName: String,
    val status: String = ReportStatus.PENDING.key,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "seller_transactions")
data class SellerTransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val buyerName: String,
    val amountEtb: Long,
    val dateLabel: String,
    val isSuccess: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleAm: String,
    val bodyEn: String,
    val bodyAm: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_user",
    val displayName: String = "Selamawit",
    val storeName: String = "Selam Store",
    val phoneEt: String = "+251 911 234 567",
    val avatarUri: String = "",
    val isBusinessAccount: Boolean = true,
    val isVerified: Boolean = true,
    val verificationStatus: String = "verified",
    val accountRole: String = "seller" // buyer, seller, admin
)

data class ListingWithDistance(
    val listing: ListingEntity,
    val distanceKm: Double,
    val isFavorite: Boolean
)

fun formatEtb(amount: Long, language: AppLanguage): String {
    val formatted = "%,d".format(amount)
    return if (language == AppLanguage.AM) "$formatted ብር" else "ETB $formatted"
}

fun formatDistance(km: Double, language: AppLanguage): String {
    val rounded = if (km < 1.0) String.format("%.1f", km.coerceAtLeast(0.2))
    else String.format("%.1f", km)
    return if (language == AppLanguage.AM) "$rounded ኪ.ሜ ርቀት" else "$rounded km away"
}

fun formatEthiopianPhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    val core = when {
        digits.startsWith("251") && digits.length >= 12 -> digits.substring(3, 12)
        digits.startsWith("0") && digits.length >= 10 -> digits.substring(1, 10)
        digits.length == 9 -> digits
        else -> return raw.trim()
    }
    return "+251 ${core.substring(0, 3)} ${core.substring(3, 6)} ${core.substring(6, 9)}"
}

fun isValidEthiopianPhone(raw: String): Boolean {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("251") -> digits.length == 12 && (digits[3] == '9' || digits[3] == '7')
        digits.startsWith("0") -> digits.length == 10 && (digits[1] == '9' || digits[1] == '7')
        digits.length == 9 -> digits[0] == '9' || digits[0] == '7'
        else -> false
    }
}

fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return (earthRadiusKm * c * 10.0).roundToInt() / 10.0
}

/**
 * Fuzzes exact coordinates for properties to protect seller/home privacy (~350m block offset).
 */
fun approximatePropertyCoordinates(lat: Double, lng: Double, seedKey: String): Pair<Double, Double> {
    val hash = seedKey.hashCode()
    val latOffset = ((hash % 9) - 4) * 0.0009
    val lngOffset = (((hash / 9) % 9) - 4) * 0.0009
    return (lat + latOffset) to (lng + lngOffset)
}

fun nearestEthiopianLocation(lat: Double, lng: Double): EthiopianLocation =
    ETHIOPIAN_LOCATIONS.minByOrNull { haversineKm(lat, lng, it.lat, it.lng) }
        ?: ETHIOPIAN_LOCATIONS.first()

fun formatCoordinatesShort(lat: Double, lng: Double): String =
    String.format("%.4f, %.4f", lat, lng)

enum class GpsStatus {
    PERMISSION_REQUIRED,
    SEARCHING,
    LOCKED_ETHIOPIA,
    OUTSIDE_ETHIOPIA,
    GPS_DISABLED
}

/**
 * Checks whether coordinates fall within Ethiopia's geographic borders.
 */
fun isWithinEthiopia(lat: Double, lng: Double): Boolean =
    lat in 3.4..14.9 && lng in 32.9..48.0

data class GeoBoundingBox(
    val minLat: Double,
    val maxLat: Double,
    val minLng: Double,
    val maxLng: Double
)

/**
 * Computes a fast SQLite bounding box for real-time spatial Room queries.
 */
fun computeBoundingBox(lat: Double, lng: Double, radiusKm: Double): GeoBoundingBox {
    val latDelta = radiusKm / 111.0
    val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
    val lngDelta = radiusKm / (111.0 * cosLat)
    return GeoBoundingBox(
        minLat = lat - latDelta,
        maxLat = lat + latDelta,
        minLng = lng - lngDelta,
        maxLng = lng + lngDelta
    )
}
