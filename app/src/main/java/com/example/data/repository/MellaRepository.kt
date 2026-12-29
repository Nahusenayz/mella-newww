package com.example.data.repository

import com.example.data.local.MellaDao
import com.example.data.local.MellaPreferences
import com.example.data.local.PreferencesManager
import com.example.data.model.AppLanguage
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
import com.example.data.model.approximatePropertyCoordinates
import com.example.data.model.computeBoundingBox
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class MellaRepository(
    private val dao: MellaDao,
    private val prefs: PreferencesManager
) {
    val listings: Flow<List<ListingEntity>> = dao.observeListings()
    val favorites: Flow<List<FavoriteEntity>> = dao.observeFavorites()
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val reports: Flow<List<ReportEntity>> = dao.observeReports()
    val transactions: Flow<List<SellerTransactionEntity>> = dao.observeTransactions()
    val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()
    val profile: Flow<UserProfileEntity?> = dao.observeProfile()
    val preferences: Flow<MellaPreferences> = prefs.preferences

    fun observeNearbyListings(lat: Double, lng: Double, radiusKm: Double): Flow<List<ListingEntity>> {
        val box = computeBoundingBox(lat, lng, radiusKm)
        return dao.observeNearbyListingsInBounds(box.minLat, box.maxLat, box.minLng, box.maxLng)
    }

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    fun observeReviews(listingId: String): Flow<List<ReviewEntity>> =
        dao.observeReviews(listingId)

    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)
    suspend fun setActiveLocation(locationId: String) = prefs.setActiveLocation(locationId)
    suspend fun setRadiusKm(radiusKm: Int) = prefs.setRadiusKm(radiusKm)
    suspend fun setSignedIn(signedIn: Boolean) = prefs.setSignedIn(signedIn)

    suspend fun ensureSeeded() {
        if (dao.countListings() > 0) return
        val now = System.currentTimeMillis()
        val hour = 3_600_000L

        val seedListings = listOf(
            ListingEntity(
                id = "lst_coffee_01",
                ownerId = "local_user",
                ownerName = "Selam Store",
                ownerVerified = true,
                categoryKey = ListingCategory.PRODUCTS.key,
                titleEn = "Yirgacheffe Specialty Roast",
                titleAm = "የይርጋጨፌ ልዩ ቡና",
                descriptionEn = "Freshly roasted washed single-origin Yirgacheffe coffee beans packed in 500g craft pouches. Floral jasmine aroma, bright citrus finish, roasted this week in Bole.",
                descriptionAm = "በዚህ ሳምንት በቦሌ የተቆላ የይርጋጨፌ ነጠላ ምንጭ ቡና። በ500 ግራም ጥቅል የቀረበ፣ የአበባ እና የሎሚ መዓዛ ያለው።",
                priceEtb = 1450,
                priceUnitEn = "500g",
                priceUnitAm = "500 ግ",
                conditionKey = "new",
                cityEn = "Addis Ababa",
                cityAm = "አዲስ አበባ",
                subCityEn = "Bole",
                subCityAm = "ቦሌ",
                approxLat = 9.0012,
                approxLng = 38.7912,
                photoKey = "coffee",
                phoneEt = "+251 911 452 890",
                ratingAvg = 4.9f,
                reviewCount = 24,
                isPromoted = true,
                isUserOwned = true,
                createdAt = now - 2 * hour
            ),
            ListingEntity(
                id = "lst_apt_02",
                ownerId = "seller_hana",
                ownerName = "Hana Estates",
                ownerVerified = true,
                categoryKey = ListingCategory.PROPERTIES.key,
                titleEn = "Sunlit 2BR Apartment",
                titleAm = "ባለ 2 መኝታ ዘመናዊ አፓርታማ",
                descriptionEn = "Bright corner 2-bedroom residence overlooking Entoto hills. Oak floors, spacious balcony, backup generator, and 24/7 security. Exact unit location is shared after scheduling a visit.",
                descriptionAm = "የእንጦጦ ተራሮችን የሚመለከት ብሩህ ባለ 2 መኝታ አፓርታማ። ሰፊ በረንዳ፣ ተጠባባቂ ጀነሬተር እና 24/7 ጥበቃ። ትክክለኛው አድራሻ በቀጠሮ ይገለጻል።",
                priceEtb = 68000,
                priceUnitEn = "/ month",
                priceUnitAm = "/ በወር",
                conditionKey = "like_new",
                cityEn = "Addis Ababa",
                cityAm = "አዲስ አበባ",
                subCityEn = "Bole",
                subCityAm = "ቦሌ",
                approxLat = 9.0068,
                approxLng = 38.7745,
                photoKey = "apartment",
                phoneEt = "+251 912 884 102",
                ratingAvg = 4.8f,
                reviewCount = 12,
                isPromoted = true,
                createdAt = now - 5 * hour
            ),
            ListingEntity(
                id = "lst_car_03",
                ownerId = "seller_dawit",
                ownerName = "Dawit Motors",
                ownerVerified = true,
                categoryKey = ListingCategory.VEHICLES.key,
                titleEn = "2022 Compact Silver SUV",
                titleAm = "2022 ሲልቨር ኮምፓክት SUV",
                descriptionEn = "Low-mileage city crossover, immaculate interior, automatic transmission, full dealer service log in Addis Ababa. Open for inspection near Kazanchis.",
                descriptionAm = "ዝቅተኛ ኪሎሜትር የነዳ ንጹህ መኪና፣ አውቶማቲክ ማርሽ፣ ሙሉ የአገልግሎት ታሪክ ያለው። ካዛንቺስ አካባቢ መመልከት ይቻላል።",
                priceEtb = 4850000,
                conditionKey = "like_new",
                cityEn = "Addis Ababa",
                cityAm = "አዲስ አበባ",
                subCityEn = "Kazanchis",
                subCityAm = "ካዛንቺስ",
                approxLat = 9.0172,
                approxLng = 38.7654,
                photoKey = "vehicle",
                phoneEt = "+251 911 772 340",
                ratingAvg = 4.7f,
                reviewCount = 9,
                isPromoted = false,
                createdAt = now - 9 * hour
            ),
            ListingEntity(
                id = "lst_kemis_04",
                ownerId = "local_user",
                ownerName = "Selam Store",
                ownerVerified = true,
                categoryKey = ListingCategory.PRODUCTS.key,
                titleEn = "Handwoven Habesha Kemis",
                titleAm = "በእጅ የተሸመነ የሐበሻ ቀሚስ",
                descriptionEn = "Fine menen cotton dress tailored with shimmering gold and berry tibeb border. Ideal for weddings, holidays, and cultural gatherings. Custom sizing in 3 days.",
                descriptionAm = "በወርቃማ እና ቀይ ጠቆር ያለ ጥበብ የተሰራ በእጅ የተሸመነ የሐበሻ ቀሚስ። ለሰርግ እና ለበዓላት ተስማሚ።",
                priceEtb = 9800,
                conditionKey = "new",
                cityEn = "Addis Ababa",
                cityAm = "አዲስ አበባ",
                subCityEn = "Piassa",
                subCityAm = "ፒያሳ",
                approxLat = 9.0321,
                approxLng = 38.7540,
                photoKey = "habesha",
                phoneEt = "+251 911 452 890",
                ratingAvg = 4.9f,
                reviewCount = 31,
                isUserOwned = true,
                createdAt = now - 14 * hour
            ),
            ListingEntity(
                id = "lst_svc_05",
                ownerId = "seller_yonas",
                ownerName = "Yonas Craft Studio",
                ownerVerified = false,
                categoryKey = ListingCategory.SERVICES.key,
                titleEn = "Home Barista & Event Catering",
                titleAm = "የቡና ሥነ-ሥርዓትና መስተንግዶ",
                descriptionEn = "Traditional Ethiopian coffee ceremony paired with modern espresso catering for corporate summits, weddings, and private gatherings across Addis Ababa.",
                descriptionAm = "ለሰርግ፣ ለስብሰባ እና ለግል ዝግጅቶች ባህላዊ የቡና ሥነ-ሥርዓት እና ዘመናዊ ኤስፕሬሶ መስተንግዶ።",
                priceEtb = 12000,
                priceUnitEn = "/ event",
                priceUnitAm = "/ ዝግጅት",
                conditionKey = "na",
                cityEn = "Addis Ababa",
                cityAm = "አዲስ አበባ",
                subCityEn = "Sarbet",
                subCityAm = "ሳርቤት",
                approxLat = 8.9990,
                approxLng = 38.7422,
                photoKey = "coffee",
                phoneEt = "+251 930 112 908",
                ratingAvg = 4.5f,
                reviewCount = 16,
                createdAt = now - 20 * hour
            ),
            ListingEntity(
                id = "lst_biz_06",
                ownerId = "local_user",
                ownerName = "Selam Store",
                ownerVerified = true,
                categoryKey = ListingCategory.BUSINESSES.key,
                titleEn = "Addis Loom Boutique",
                titleAm = "አዲስ ሉም ቡቲክ",
                descriptionEn = "Flagship showroom featuring curated Ethiopian textiles, scarves, and bridal tibeb sets. Walk-in consultations Tuesday through Sunday.",
                descriptionAm = "ዘመናዊ የኢትዮጵያ ልብሶች፣ ሻሾች እና የሙሽራ ጥበብ የሚገኙበት ሾውሩም። ከማክሰኞ እስከ እሁድ ክፍት ነው።",
                priceEtb = 3500,
                priceUnitEn = "from",
                priceUnitAm = "ከ",
                conditionKey = "na",
                cityEn = "Addis Ababa",
                cityAm = "አዲስ አበባ",
                subCityEn = "Old Airport",
                subCityAm = "ኦልድ ኤርፖርት",
                approxLat = 8.9918,
                approxLng = 38.7295,
                photoKey = "habesha",
                phoneEt = "+251 911 452 890",
                ratingAvg = 4.6f,
                reviewCount = 18,
                isUserOwned = true,
                createdAt = now - 28 * hour
            ),
            ListingEntity(
                id = "lst_job_07",
                ownerId = "seller_hana",
                ownerName = "Bole Skyline Realty",
                ownerVerified = true,
                categoryKey = ListingCategory.JOBS.key,
                titleEn = "Property Leasing Coordinator",
                titleAm = "የንብረት ኪራይ አስተባባሪ",
                descriptionEn = "Full-time bilingual coordinator needed for residential leasing near Bole Medhanialem. Competitive base salary plus commission.",
                descriptionAm = "ቦሌ መድኃኔዓለም አካባቢ ባለሙሉ ሰዓት የኪራይ አስተባባሪ እንፈልጋለን። ጥሩ ደመወዝ እና ኮሚሽን።",
                priceEtb = 28000,
                priceUnitEn = "/ month",
                priceUnitAm = "/ በወር",
                conditionKey = "na",
                cityEn = "Addis Ababa",
                cityAm = "አዲስ አበባ",
                subCityEn = "CMC",
                subCityAm = "ሲኤምሲ",
                approxLat = 9.0195,
                approxLng = 38.8312,
                photoKey = "apartment",
                phoneEt = "+251 912 884 102",
                ratingAvg = 4.4f,
                reviewCount = 7,
                createdAt = now - 36 * hour
            ),
            ListingEntity(
                id = "lst_prop_08",
                ownerId = "local_user",
                ownerName = "Selam Store",
                ownerVerified = true,
                categoryKey = ListingCategory.PROPERTIES.key,
                titleEn = "Furnished Studio Near Atlas",
                titleAm = "አትላስ አካባቢ የተሟላ ስቱዲዮ",
                descriptionEn = "Quiet furnished studio ideal for remote professionals. Fast fiber internet, sunlit terrace, flexible quarterly terms.",
                descriptionAm = "ለባለሙያዎች ተስማሚ የሆነ ጸጥ ያለ የተሟላ ስቱዲዮ። ፈጣን ፋይበር ኢንተርኔት እና ሰፊ በረንዳ።",
                priceEtb = 42000,
                priceUnitEn = "/ month",
                priceUnitAm = "/ በወር",
                conditionKey = "like_new",
                cityEn = "Addis Ababa",
                cityAm = "አዲስ አበባ",
                subCityEn = "Bole",
                subCityAm = "ቦሌ",
                approxLat = 9.0095,
                approxLng = 38.7810,
                photoKey = "apartment",
                phoneEt = "+251 911 452 890",
                ratingAvg = 4.7f,
                reviewCount = 11,
                isUserOwned = true,
                createdAt = now - 42 * hour
            )
        )

        dao.insertListings(seedListings)
        dao.addFavorite(FavoriteEntity("lst_coffee_01", now - hour))
        dao.addFavorite(FavoriteEntity("lst_habesha_04".replace("habesha", "kemis"), now - 2 * hour))

        dao.upsertProfile(UserProfileEntity())

        dao.insertConversations(
            listOf(
                ConversationEntity(
                    id = "conv_01",
                    listingId = "lst_apt_02",
                    listingTitle = "Sunlit 2BR Apartment",
                    peerName = "Hana Estates",
                    peerVerified = true,
                    lastMessage = "Saturday morning at 10:30 AM works well for the viewing.",
                    unreadCount = 1,
                    updatedAt = now - 35 * 60_000L
                ),
                ConversationEntity(
                    id = "conv_02",
                    listingId = "lst_car_03",
                    listingTitle = "2022 Compact Silver SUV",
                    peerName = "Dawit Motors",
                    peerVerified = true,
                    lastMessage = "Service booklet is ready for your inspection near Kazanchis.",
                    unreadCount = 0,
                    updatedAt = now - 3 * hour
                )
            )
        )
        dao.insertMessages(
            listOf(
                MessageEntity(
                    id = "msg_01",
                    conversationId = "conv_01",
                    isMine = true,
                    senderName = "Selamawit",
                    body = "Selam Hana, is the 2BR apartment in Bole still available for rent?",
                    createdAt = now - 90 * 60_000L
                ),
                MessageEntity(
                    id = "msg_02",
                    conversationId = "conv_01",
                    isMine = false,
                    senderName = "Hana Estates",
                    body = "Selam! Yes it is available. Would you like to schedule a viewing?",
                    createdAt = now - 60 * 60_000L
                ),
                MessageEntity(
                    id = "msg_03",
                    conversationId = "conv_01",
                    isMine = false,
                    senderName = "Hana Estates",
                    body = "Saturday morning at 10:30 AM works well for the viewing.",
                    createdAt = now - 35 * 60_000L
                ),
                MessageEntity(
                    id = "msg_04",
                    conversationId = "conv_02",
                    isMine = true,
                    senderName = "Selamawit",
                    body = "Does the SUV include its full maintenance history?",
                    createdAt = now - 4 * hour
                ),
                MessageEntity(
                    id = "msg_05",
                    conversationId = "conv_02",
                    isMine = false,
                    senderName = "Dawit Motors",
                    body = "Service booklet is ready for your inspection near Kazanchis.",
                    createdAt = now - 3 * hour
                )
            )
        )

        dao.insertReviews(
            listOf(
                ReviewEntity("rev_01", "lst_coffee_01", "Abebe T.", 5, "Incredible jasmine aroma, delivered hot and fresh in Bole.", now - 8 * hour),
                ReviewEntity("rev_02", "lst_coffee_01", "Marta K.", 5, "Best roasted Yirgacheffe I have purchased locally.", now - 24 * hour),
                ReviewEntity("rev_03", "lst_apt_02", "Daniel M.", 5, "Sunlit balcony and quiet building with reliable power backup.", now - 16 * hour),
                ReviewEntity("rev_04", "lst_kemis_04", "Tigist G.", 5, "Stitching and tibeb detail are museum-grade.", now - 30 * hour)
            )
        )

        dao.insertTransactions(
            listOf(
                SellerTransactionEntity("tx_01", "Yirgacheffe Roast (x4)", "Biruk Alemu", 5800, "Friday, 27 Dec", true, now - 10 * hour),
                SellerTransactionEntity("tx_02", "Habesha Kemis Custom", "Liya Tesfaye", 9800, "Wednesday, 25 Dec", true, now - 34 * hour),
                SellerTransactionEntity("tx_03", "Studio Deposit Hold", "Samuel Kebede", 21000, "Monday, 23 Dec", true, now - 62 * hour)
            )
        )

        dao.insertNotifications(
            listOf(
                NotificationEntity(
                    id = "notif_01",
                    titleEn = "New nearby message",
                    titleAm = "አዲስ መልዕክት",
                    bodyEn = "Hana Estates replied about Sunlit 2BR Apartment in Bole.",
                    bodyAm = "ሀና እስቴትስ ስለ ቦሌ አፓርታማ መልስ ሰጥተዋል።",
                    isRead = false,
                    createdAt = now - 35 * 60_000L
                ),
                NotificationEntity(
                    id = "notif_02",
                    titleEn = "Listing verified",
                    titleAm = "ማስታወቂያ ተረጋግጧል",
                    bodyEn = "Yirgacheffe Specialty Roast is featured in your Bole radar zone.",
                    bodyAm = "የይርጋጨፌ ልዩ ቡና በቦሌ አካባቢ ታይቶአል።",
                    isRead = false,
                    createdAt = now - 4 * hour
                )
            )
        )
    }

    suspend fun toggleFavorite(listingId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.removeFavorite(listingId)
        else dao.addFavorite(FavoriteEntity(listingId))
    }

    suspend fun createListing(
        title: String,
        description: String,
        priceEtb: Long,
        category: ListingCategory,
        conditionKey: String,
        cityEn: String,
        cityAm: String,
        subCityEn: String,
        subCityAm: String,
        lat: Double,
        lng: Double,
        locationSource: String,
        photoKey: String,
        phoneEt: String,
        storeName: String,
        isVerified: Boolean,
        isPromoted: Boolean = false
    ): ListingEntity {
        val id = "lst_${UUID.randomUUID().toString().take(8)}"
        val (safeLat, safeLng) = if (category == ListingCategory.PROPERTIES) {
            approximatePropertyCoordinates(lat, lng, id)
        } else {
            lat to lng
        }
        val entity = ListingEntity(
            id = id,
            ownerId = "local_user",
            ownerName = storeName,
            ownerVerified = isVerified,
            categoryKey = category.key,
            titleEn = title.trim(),
            titleAm = title.trim(),
            descriptionEn = description.trim(),
            descriptionAm = description.trim(),
            priceEtb = priceEtb,
            conditionKey = conditionKey,
            cityEn = cityEn,
            cityAm = cityAm,
            subCityEn = subCityEn,
            subCityAm = subCityAm,
            approxLat = safeLat,
            approxLng = safeLng,
            locationSource = locationSource,
            photoKey = photoKey,
            phoneEt = phoneEt,
            ratingAvg = 5.0f,
            reviewCount = 0,
            isPromoted = isPromoted,
            isUserOwned = true,
            status = "active",
            createdAt = System.currentTimeMillis()
        )
        dao.insertListing(entity)
        return entity
    }

    suspend fun updateListing(entity: ListingEntity) {
        dao.updateListing(entity)
    }

    suspend fun setListingPromoted(listingId: String, isPromoted: Boolean) {
        dao.setListingPromoted(listingId, isPromoted)
    }

    suspend fun setListingStatus(listingId: String, status: String) {
        dao.setListingStatus(listingId, status)
    }

    suspend fun setListingVerified(listingId: String, verified: Boolean) {
        dao.setListingVerified(listingId, verified)
    }

    suspend fun deleteListing(listingId: String) {
        dao.deleteListing(listingId)
        dao.removeFavorite(listingId)
    }

    suspend fun startOrGetConversation(listing: ListingEntity): String {
        val convId = "conv_${listing.id}"
        val now = System.currentTimeMillis()
        dao.upsertConversation(
            ConversationEntity(
                id = convId,
                listingId = listing.id,
                listingTitle = listing.titleEn,
                peerName = listing.ownerName,
                peerVerified = listing.ownerVerified,
                lastMessage = "Started conversation",
                unreadCount = 0,
                updatedAt = now
            )
        )
        return convId
    }

    suspend fun sendMessage(
        conversationId: String,
        listingId: String,
        listingTitle: String,
        peerName: String,
        peerVerified: Boolean,
        senderName: String,
        body: String
    ) {
        val now = System.currentTimeMillis()
        dao.insertMessage(
            MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = conversationId,
                isMine = true,
                senderName = senderName,
                body = body.trim(),
                createdAt = now
            )
        )
        dao.upsertConversation(
            ConversationEntity(
                id = conversationId,
                listingId = listingId,
                listingTitle = listingTitle,
                peerName = peerName,
                peerVerified = peerVerified,
                lastMessage = body.trim(),
                unreadCount = 0,
                updatedAt = now
            )
        )
    }

    suspend fun markConversationRead(conversationId: String) = dao.markConversationRead(conversationId)

    suspend fun addReview(listingId: String, authorName: String, rating: Int, comment: String) {
        dao.insertReview(
            ReviewEntity(
                id = "rev_${UUID.randomUUID().toString().take(8)}",
                listingId = listingId,
                authorName = authorName,
                rating = rating.coerceIn(1, 5),
                comment = comment.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
        val reviews = dao.getReviewsForListingSync().filter { it.listingId == listingId }
        if (reviews.isNotEmpty()) {
            val avg = reviews.map { it.rating }.average().toFloat()
            dao.updateListingRating(listingId, avg, reviews.size)
        }
    }

    suspend fun submitReport(listingId: String, listingTitle: String, reason: String, reporterName: String) {
        dao.insertReport(
            ReportEntity(
                id = "rep_${UUID.randomUUID().toString().take(8)}",
                listingId = listingId,
                listingTitle = listingTitle,
                reason = reason.trim(),
                reporterName = reporterName,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateReportStatus(reportId: String, status: String) =
        dao.updateReportStatus(reportId, status)

    suspend fun saveProfile(profile: UserProfileEntity) = dao.upsertProfile(profile)

    suspend fun markNotificationsRead() = dao.markAllNotificationsRead()
}
