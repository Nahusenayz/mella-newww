package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppLanguage
import com.example.data.model.ConversationEntity
import com.example.data.model.ETHIOPIAN_LOCATIONS
import com.example.data.model.EthiopianLocation
import com.example.data.model.GpsStatus
import com.example.data.model.ListingCategory
import com.example.data.model.ListingEntity
import com.example.data.model.ListingWithDistance
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.ReportEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SellerTimeframe
import com.example.data.model.SellerTransactionEntity
import com.example.data.model.SortOrder
import com.example.data.model.UserProfileEntity
import com.example.data.model.approximatePropertyCoordinates
import com.example.data.model.formatEthiopianPhone
import com.example.data.model.haversineKm
import com.example.data.model.isWithinEthiopia
import com.example.data.model.nearestEthiopianLocation
import com.example.data.repository.MellaRepository
import com.example.location.LocationHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MellaUiState(
    val isLoading: Boolean = true,
    val isSignedIn: Boolean = true,
    val language: AppLanguage = AppLanguage.EN,
    val activeLocation: EthiopianLocation = ETHIOPIAN_LOCATIONS.first(),
    val resolvedPlaceShort: String? = null,
    val resolvedPlaceFull: String? = null,
    val userCoords: Pair<Double, Double>? = null,
    val gpsStatus: GpsStatus = GpsStatus.PERMISSION_REQUIRED,
    val isUsingGps: Boolean = false,
    val radiusKm: Int = 10,
    val selectedCategory: ListingCategory = ListingCategory.ALL,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.POPULAR,
    val maxPriceEtb: Long? = null,
    val allListings: List<ListingWithDistance> = emptyList(),
    val filteredListings: List<ListingWithDistance> = emptyList(),
    val radarListings: List<ListingWithDistance> = emptyList(),
    val favoriteListings: List<ListingWithDistance> = emptyList(),
    val myListings: List<ListingWithDistance> = emptyList(),
    val conversations: List<ConversationEntity> = emptyList(),
    val transactions: List<SellerTransactionEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val reports: List<ReportEntity> = emptyList(),
    val profile: UserProfileEntity = UserProfileEntity(),
    val sellerTimeframe: SellerTimeframe = SellerTimeframe.MONTHLY
)

private data class FilterState(
    val category: ListingCategory = ListingCategory.ALL,
    val query: String = "",
    val sort: SortOrder = SortOrder.POPULAR,
    val maxPrice: Long? = null,
    val gpsCoords: Pair<Double, Double>? = null,
    val resolvedPlaceShort: String? = null,
    val resolvedPlaceFull: String? = null,
    val gpsStatus: GpsStatus = GpsStatus.PERMISSION_REQUIRED,
    val sellerTimeframe: SellerTimeframe = SellerTimeframe.MONTHLY
)

private data class SpatialQueryKey(
    val originLat: Double,
    val originLng: Double,
    val radiusKm: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
class MellaViewModel(
    private val repository: MellaRepository,
    private val locationHelper: LocationHelper
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())
    private val activeListingId = MutableStateFlow<String?>(null)
    private val activeConversationId = MutableStateFlow<String?>(null)
    private var locationJob: Job? = null

    private val _messagesToast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _messagesToast.asSharedFlow()

    val currentListingReviews: StateFlow<List<ReviewEntity>> = activeListingId
        .flatMapLatest { id -> if (id != null) repository.observeReviews(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentConversationMessages: StateFlow<List<MessageEntity>> = activeConversationId
        .flatMapLatest { id -> if (id != null) repository.observeMessages(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Real-time spatial SQL bounding-box query driven directly by live GPS coordinates & radius.
    private val spatialQueryKey = combine(repository.preferences, filterState) { prefs, filter ->
        val fallback = ETHIOPIAN_LOCATIONS.firstOrNull { it.id == prefs.activeLocationId }
            ?: ETHIOPIAN_LOCATIONS.first()
        val liveEt = filter.gpsCoords?.takeIf { isWithinEthiopia(it.first, it.second) }
        val lat = liveEt?.first ?: fallback.lat
        val lng = liveEt?.second ?: fallback.lng
        SpatialQueryKey(lat, lng, prefs.radiusKm)
    }.distinctUntilChanged()

    private val nearbyBoundsListings = spatialQueryKey
        .flatMapLatest { key ->
            repository.observeNearbyListings(key.originLat, key.originLng, key.radiusKm.toDouble())
                .map { entities -> key to entities }
        }

    val uiState: StateFlow<MellaUiState> = combine(
        combine(
            repository.listings,
            nearbyBoundsListings,
            repository.favorites,
            repository.preferences,
            filterState
        ) { listings, (spatialKey, boundsEntities), favorites, prefs, filter ->
            val favSet = favorites.map { it.listingId }.toSet()
            val liveEthiopiaCoords = filter.gpsCoords?.takeIf { isWithinEthiopia(it.first, it.second) }
            val location = liveEthiopiaCoords?.let { (lat, lng) ->
                nearestEthiopianLocation(lat, lng)
            } ?: ETHIOPIAN_LOCATIONS.firstOrNull { it.id == prefs.activeLocationId }
                ?: ETHIOPIAN_LOCATIONS.first()
            val originLat = spatialKey.originLat
            val originLng = spatialKey.originLng

            val mapped = listings.map { entity ->
                ListingWithDistance(
                    listing = entity,
                    distanceKm = haversineKm(originLat, originLng, entity.approxLat, entity.approxLng),
                    isFavorite = favSet.contains(entity.id)
                )
            }

            // Refine bounding-box SQL results with exact Haversine distance filtering.
            val radar = boundsEntities.map { entity ->
                ListingWithDistance(
                    listing = entity,
                    distanceKm = haversineKm(originLat, originLng, entity.approxLat, entity.approxLng),
                    isFavorite = favSet.contains(entity.id)
                )
            }.filter { item ->
                (filter.category == ListingCategory.ALL || item.listing.categoryKey == filter.category.key) &&
                    item.distanceKm <= prefs.radiusKm.toDouble()
            }.sortedBy { it.distanceKm }

            // Public discovery only shows active listings; Admin Console reads allListings.
            val activeOnly = mapped.filter { it.listing.status == "active" }

            val query = filter.query.trim().lowercase()
            val filtered = activeOnly.filter { item ->
                val matchesCat = filter.category == ListingCategory.ALL ||
                    item.listing.categoryKey == filter.category.key
                val matchesQuery = query.isEmpty() ||
                    item.listing.titleEn.lowercase().contains(query) ||
                    item.listing.titleAm.lowercase().contains(query) ||
                    item.listing.subCityEn.lowercase().contains(query) ||
                    item.listing.descriptionEn.lowercase().contains(query)
                val matchesPrice = filter.maxPrice == null || item.listing.priceEtb <= filter.maxPrice
                matchesCat && matchesQuery && matchesPrice
            }.let { list ->
                when (filter.sort) {
                    SortOrder.POPULAR -> list.sortedWith(
                        compareByDescending<ListingWithDistance> { it.listing.isPromoted }
                            .thenByDescending { it.listing.ratingAvg }
                    )
                    SortOrder.NEAREST -> list.sortedBy { it.distanceKm }
                    SortOrder.PRICE_LOW -> list.sortedBy { it.listing.priceEtb }
                    SortOrder.NEWEST -> list.sortedByDescending { it.listing.createdAt }
                }
            }

            QuadState(
                isSignedIn = prefs.isSignedIn,
                language = prefs.language,
                activeLocation = location,
                resolvedPlaceShort = filter.resolvedPlaceShort,
                resolvedPlaceFull = filter.resolvedPlaceFull,
                gpsCoords = filter.gpsCoords,
                gpsStatus = filter.gpsStatus,
                usingEthiopiaGps = liveEthiopiaCoords != null,
                radiusKm = prefs.radiusKm,
                filter = filter,
                all = mapped,
                filtered = filtered,
                radar = radar,
                favorites = activeOnly.filter { it.isFavorite },
                mine = mapped.filter { it.listing.isUserOwned }
            )
        },
        repository.conversations,
        repository.transactions,
        repository.notifications,
        combine(repository.reports, repository.profile) { r, p -> r to (p ?: UserProfileEntity()) }
    ) { core, convs, txs, notifs, (reports, profile) ->
        MellaUiState(
            isLoading = false,
            isSignedIn = core.isSignedIn,
            language = core.language,
            activeLocation = core.activeLocation,
            resolvedPlaceShort = core.resolvedPlaceShort,
            resolvedPlaceFull = core.resolvedPlaceFull,
            userCoords = core.gpsCoords,
            gpsStatus = core.gpsStatus,
            isUsingGps = core.usingEthiopiaGps,
            radiusKm = core.radiusKm,
            selectedCategory = core.filter.category,
            searchQuery = core.filter.query,
            sortOrder = core.filter.sort,
            maxPriceEtb = core.filter.maxPrice,
            allListings = core.all,
            filteredListings = core.filtered,
            radarListings = core.radar,
            favoriteListings = core.favorites,
            myListings = core.mine,
            conversations = convs,
            transactions = txs,
            notifications = notifs,
            reports = reports,
            profile = profile,
            sellerTimeframe = core.filter.sellerTimeframe
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MellaUiState())

    private data class QuadState(
        val isSignedIn: Boolean,
        val language: AppLanguage,
        val activeLocation: EthiopianLocation,
        val resolvedPlaceShort: String?,
        val resolvedPlaceFull: String?,
        val gpsCoords: Pair<Double, Double>?,
        val gpsStatus: GpsStatus,
        val usingEthiopiaGps: Boolean,
        val radiusKm: Int,
        val filter: FilterState,
        val all: List<ListingWithDistance>,
        val filtered: List<ListingWithDistance>,
        val radar: List<ListingWithDistance>,
        val favorites: List<ListingWithDistance>,
        val mine: List<ListingWithDistance>
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        startRealtimeLocationUpdates(silent = true)
    }

    /**
     * Automatically fetches current GPS coordinates via FusedLocationProviderClient,
     * validates whether they lie within Ethiopia, and listens continuously for movement
     * to re-query nearby listings in real time.
     */
    fun startRealtimeLocationUpdates(silent: Boolean = false) {
        if (!locationHelper.hasLocationPermission()) {
            filterState.value = filterState.value.copy(gpsStatus = GpsStatus.PERMISSION_REQUIRED)
            return
        }
        if (!locationHelper.isLocationEnabled()) {
            filterState.value = filterState.value.copy(gpsStatus = GpsStatus.GPS_DISABLED)
            if (!silent) emitToast("Turn on device GPS to detect your live location")
            return
        }
        locationJob?.cancel()
        filterState.value = filterState.value.copy(gpsStatus = GpsStatus.SEARCHING)
        locationJob = viewModelScope.launch {
            val fresh = locationHelper.getFreshCoordinates()
            if (fresh != null) {
                applyGpsFix(fresh, silent = silent)
            }
            locationHelper.observeLocationUpdates().collect { coords ->
                applyGpsFix(coords, silent = true)
            }
        }
    }

    private suspend fun applyGpsFix(coords: Pair<Double, Double>, silent: Boolean) {
        val inEthiopia = isWithinEthiopia(coords.first, coords.second)
        val status = if (inEthiopia) GpsStatus.LOCKED_ETHIOPIA else GpsStatus.OUTSIDE_ETHIOPIA
        val geocoded = locationHelper.reverseGeocodePlace(coords.first, coords.second)
        val fallbackNearest = if (inEthiopia) nearestEthiopianLocation(coords.first, coords.second) else null
        val shortName = geocoded?.shortName ?: fallbackNearest?.areaEn
        val fullName = geocoded?.fullLabel ?: fallbackNearest?.let { "${it.areaEn}, ${it.cityEn}" }

        filterState.value = filterState.value.copy(
            gpsCoords = coords,
            resolvedPlaceShort = shortName,
            resolvedPlaceFull = fullName,
            gpsStatus = status
        )
        if (!silent) {
            if (shortName != null) {
                emitToast("Location updated: $shortName")
            } else if (inEthiopia) {
                emitToast("GPS locked in Ethiopia")
            } else {
                emitToast("GPS detected outside Ethiopia")
            }
        }
    }

    fun selectListing(listingId: String?) {
        activeListingId.value = listingId
    }

    fun selectConversation(conversationId: String?) {
        activeConversationId.value = conversationId
        if (conversationId != null) {
            viewModelScope.launch { repository.markConversationRead(conversationId) }
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.language == AppLanguage.EN) AppLanguage.AM else AppLanguage.EN
        viewModelScope.launch { repository.setLanguage(next) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setSearchQuery(query: String) {
        filterState.value = filterState.value.copy(query = query)
    }

    fun selectCategory(category: ListingCategory) {
        filterState.value = filterState.value.copy(category = category)
    }

    fun applyFilters(sort: SortOrder, maxPriceEtb: Long?, radiusKm: Int) {
        filterState.value = filterState.value.copy(sort = sort, maxPrice = maxPriceEtb)
        viewModelScope.launch { repository.setRadiusKm(radiusKm) }
    }

    fun resetFilters() {
        filterState.value = filterState.value.copy(
            category = ListingCategory.ALL,
            query = "",
            sort = SortOrder.POPULAR,
            maxPrice = null
        )
        viewModelScope.launch { repository.setRadiusKm(10) }
    }

    fun selectLocation(location: EthiopianLocation) {
        locationJob?.cancel()
        filterState.value = filterState.value.copy(
            gpsCoords = null,
            resolvedPlaceShort = null,
            resolvedPlaceFull = null,
            gpsStatus = GpsStatus.PERMISSION_REQUIRED
        )
        viewModelScope.launch {
            repository.setActiveLocation(location.id)
            emitToast("Location set to ${location.areaEn}, ${location.cityEn}")
        }
    }

    fun setRadiusKm(radiusKm: Int) {
        viewModelScope.launch { repository.setRadiusKm(radiusKm) }
    }

    fun setSellerTimeframe(timeframe: SellerTimeframe) {
        filterState.value = filterState.value.copy(sellerTimeframe = timeframe)
    }

    fun refreshGpsLocation() {
        startRealtimeLocationUpdates(silent = false)
    }

    fun toggleFavorite(item: ListingWithDistance) {
        viewModelScope.launch {
            repository.toggleFavorite(item.listing.id, item.isFavorite)
            val msg = if (!item.isFavorite) "Saved to favorites" else "Removed from favorites"
            emitToast(msg)
        }
    }

    fun createListing(
        title: String,
        description: String,
        priceEtb: Long,
        category: ListingCategory,
        conditionKey: String,
        location: EthiopianLocation,
        useCurrentGps: Boolean,
        photoKey: String,
        phoneEt: String,
        isPromoted: Boolean = false,
        onCreated: () -> Unit
    ) {
        val state = uiState.value
        val profile = state.profile
        val liveCoords = if (useCurrentGps) {
            state.userCoords?.takeIf { isWithinEthiopia(it.first, it.second) }
        } else null
        val targetLat = liveCoords?.first ?: location.lat
        val targetLng = liveCoords?.second ?: location.lng
        val source = if (liveCoords != null) "gps" else "manual"
        val resolvedArea = if (liveCoords != null) nearestEthiopianLocation(targetLat, targetLng) else location

        viewModelScope.launch {
            repository.createListing(
                title = title,
                description = description,
                priceEtb = priceEtb,
                category = category,
                conditionKey = conditionKey,
                cityEn = resolvedArea.cityEn,
                cityAm = resolvedArea.cityAm,
                subCityEn = resolvedArea.areaEn,
                subCityAm = resolvedArea.areaAm,
                lat = targetLat,
                lng = targetLng,
                locationSource = source,
                photoKey = photoKey,
                phoneEt = formatEthiopianPhone(phoneEt),
                storeName = profile.storeName.ifBlank { profile.displayName },
                isVerified = profile.isVerified,
                isPromoted = isPromoted
            )
            emitToast(if (source == "gps") "Listing published with Ethiopia GPS!" else "Listing published!")
            onCreated()
        }
    }

    fun updateListing(
        existing: ListingEntity,
        title: String,
        description: String,
        priceEtb: Long,
        category: ListingCategory,
        conditionKey: String,
        location: EthiopianLocation,
        useCurrentGps: Boolean,
        photoKey: String,
        phoneEt: String,
        isPromoted: Boolean,
        isVerified: Boolean,
        status: String,
        onUpdated: () -> Unit
    ) {
        val liveCoords = if (useCurrentGps) {
            uiState.value.userCoords?.takeIf { isWithinEthiopia(it.first, it.second) }
        } else null
        val rawLat = liveCoords?.first ?: location.lat
        val rawLng = liveCoords?.second ?: location.lng
        val (safeLat, safeLng) = if (category == ListingCategory.PROPERTIES) {
            approximatePropertyCoordinates(rawLat, rawLng, existing.id)
        } else {
            rawLat to rawLng
        }
        val source = if (liveCoords != null) "gps" else existing.locationSource
        val area = if (liveCoords != null) nearestEthiopianLocation(rawLat, rawLng) else location

        viewModelScope.launch {
            repository.updateListing(
                existing.copy(
                    titleEn = title.trim(),
                    titleAm = title.trim(),
                    descriptionEn = description.trim(),
                    descriptionAm = description.trim(),
                    priceEtb = priceEtb,
                    categoryKey = category.key,
                    conditionKey = conditionKey,
                    cityEn = area.cityEn,
                    cityAm = area.cityAm,
                    subCityEn = area.areaEn,
                    subCityAm = area.areaAm,
                    approxLat = safeLat,
                    approxLng = safeLng,
                    locationSource = source,
                    photoKey = photoKey,
                    phoneEt = formatEthiopianPhone(phoneEt),
                    isPromoted = isPromoted,
                    ownerVerified = isVerified,
                    status = status
                )
            )
            emitToast("Listing updated in real time")
            onUpdated()
        }
    }

    fun toggleListingPromoted(listing: ListingEntity) {
        viewModelScope.launch {
            repository.setListingPromoted(listing.id, !listing.isPromoted)
            emitToast(if (!listing.isPromoted) "Listing featured" else "Removed from featured")
        }
    }

    fun toggleListingStatus(listing: ListingEntity) {
        val next = if (listing.status == "active") "paused" else "active"
        viewModelScope.launch {
            repository.setListingStatus(listing.id, next)
            emitToast("Listing marked as $next")
        }
    }

    fun toggleListingVerified(listing: ListingEntity) {
        viewModelScope.launch {
            repository.setListingVerified(listing.id, !listing.ownerVerified)
            emitToast(if (!listing.ownerVerified) "Seller verified" else "Verification removed")
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            repository.deleteListing(listingId)
            emitToast("Listing deleted")
        }
    }

    fun startConversation(listing: ListingEntity, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val convId = repository.startOrGetConversation(listing)
            activeConversationId.value = convId
            onReady(convId)
        }
    }

    fun sendMessage(conversation: ConversationEntity, body: String) {
        if (body.isBlank()) return
        val sender = uiState.value.profile.displayName
        viewModelScope.launch {
            repository.sendMessage(
                conversationId = conversation.id,
                listingId = conversation.listingId,
                listingTitle = conversation.listingTitle,
                peerName = conversation.peerName,
                peerVerified = conversation.peerVerified,
                senderName = sender,
                body = body
            )
        }
    }

    fun submitReview(listingId: String, rating: Int, comment: String) {
        if (comment.isBlank()) return
        viewModelScope.launch {
            repository.addReview(listingId, uiState.value.profile.displayName, rating, comment)
            emitToast("Review posted")
        }
    }

    fun submitReport(listing: ListingEntity, reason: String) {
        if (reason.isBlank()) return
        viewModelScope.launch {
            repository.submitReport(
                listingId = listing.id,
                listingTitle = listing.titleEn,
                reason = reason,
                reporterName = uiState.value.profile.displayName
            )
            emitToast("Report submitted for moderation")
        }
    }

    fun updateReportStatus(reportId: String, status: String) {
        viewModelScope.launch {
            repository.updateReportStatus(reportId, status)
            emitToast("Report marked as $status")
        }
    }

    fun saveProfile(displayName: String, storeName: String, phoneEt: String, isBusiness: Boolean) {
        val current = uiState.value.profile
        viewModelScope.launch {
            repository.saveProfile(
                current.copy(
                    displayName = displayName.trim().ifBlank { current.displayName },
                    storeName = storeName.trim().ifBlank { current.storeName },
                    phoneEt = formatEthiopianPhone(phoneEt),
                    isBusinessAccount = isBusiness
                )
            )
            emitToast("Profile saved")
        }
    }

    fun updateProfileAvatar(uri: String) {
        val current = uiState.value.profile
        viewModelScope.launch {
            repository.saveProfile(current.copy(avatarUri = uri))
            emitToast("Profile photo updated")
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.setSignedIn(false)
            emitToast("Signed out")
        }
    }

    fun signIn(displayName: String, storeName: String, phoneEt: String) {
        val current = uiState.value.profile
        viewModelScope.launch {
            repository.saveProfile(
                current.copy(
                    displayName = displayName.trim().ifBlank { current.displayName },
                    storeName = storeName.trim().ifBlank { current.storeName },
                    phoneEt = if (phoneEt.isNotBlank()) formatEthiopianPhone(phoneEt) else current.phoneEt
                )
            )
            repository.setSignedIn(true)
            emitToast("Welcome back to Mella!")
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch { repository.markNotificationsRead() }
    }

    private fun emitToast(text: String) {
        _messagesToast.tryEmit(text)
    }

    class Factory(
        private val repository: MellaRepository,
        private val locationHelper: LocationHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MellaViewModel(repository, locationHelper) as T
    }
}
