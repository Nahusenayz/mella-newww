package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.i18n.mellaStrings
import com.example.ui.components.MellaBottomBar
import com.example.ui.components.MellaNavigationRail
import com.example.ui.components.MellaTab
import com.example.ui.screens.AccountModerationScreen
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.CreateListingScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeDiscoveryScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.MessagesInboxScreen
import com.example.ui.screens.RadarMapScreen
import com.example.ui.screens.SellerSuiteScreen
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaTheme

private sealed interface SubScreen {
    data object None : SubScreen
    data class ListingDetail(val listingId: String) : SubScreen
    data class ChatThread(val conversationId: String) : SubScreen
    data class CreateOrEditListing(
        val existingListingId: String? = null,
        val isAdminMode: Boolean = false,
        val returnToAdmin: Boolean = false
    ) : SubScreen
    data object Account : SubScreen
    data object AdminConsole : SubScreen
}

@Composable
fun MellaApp(viewModel: MellaViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reviews by viewModel.currentListingReviews.collectAsStateWithLifecycle()
    val chatMessages by viewModel.currentConversationMessages.collectAsStateWithLifecycle()

    val isAmharic = state.language == AppLanguage.AM
    val strings = remember(state.language) { mellaStrings(state.language) }

    var currentTab by remember { mutableStateOf(MellaTab.HOME) }
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Automatically request/start real-time GPS discovery on startup (falls back smoothly if denied).
    val startupLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            viewModel.startRealtimeLocationUpdates(silent = false)
        }
    }

    LaunchedEffect(Unit) {
        if (!state.isUsingGps) {
            startupLocationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.startRealtimeLocationUpdates(silent = true)
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { text ->
            snackbarHostState.showSnackbar(text)
        }
    }

    val unreadMessages = state.conversations.sumOf { it.unreadCount }

    MellaTheme(isAmharic = isAmharic) {
        if (!state.isSignedIn) {
            MellaSignInScreen(
                initialName = state.profile.displayName,
                initialStore = state.profile.storeName,
                initialPhone = state.profile.phoneEt,
                isAmharic = isAmharic,
                onToggleLanguage = viewModel::toggleLanguage,
                onSignIn = { name, store, phone ->
                    viewModel.signIn(name, store, phone)
                    currentTab = MellaTab.HOME
                    subScreen = SubScreen.None
                }
            )
            return@MellaTheme
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MellaBackground)
        ) {
            val isExpanded = maxWidth >= 840.dp
            val showChrome = subScreen is SubScreen.None

            Scaffold(
                containerColor = MellaBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showChrome && !isExpanded) {
                        MellaBottomBar(
                            currentTab = currentTab,
                            unreadMessages = unreadMessages,
                            strings = strings,
                            onSelect = { currentTab = it }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    if (showChrome && isExpanded) {
                        MellaNavigationRail(
                            currentTab = currentTab,
                            strings = strings,
                            onSelect = { currentTab = it }
                        )
                    }

                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        val contentModifier = if (isExpanded && currentTab != MellaTab.MAP) {
                            Modifier.widthIn(max = 760.dp)
                        } else {
                            Modifier.fillMaxSize()
                        }

                        Box(modifier = contentModifier) {
                            Crossfade(
                                targetState = subScreen to currentTab,
                                label = "screen_transition"
                            ) { (activeSub, activeTab) ->
                                when (activeSub) {
                                    is SubScreen.ListingDetail -> {
                                        val item = state.allListings.firstOrNull {
                                            it.listing.id == activeSub.listingId
                                        }
                                        if (item != null) {
                                            ListingDetailScreen(
                                                item = item,
                                                reviews = reviews,
                                                language = state.language,
                                                strings = strings,
                                                onBack = {
                                                    viewModel.selectListing(null)
                                                    subScreen = SubScreen.None
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(item) },
                                                onMessageSeller = {
                                                    viewModel.startConversation(item.listing) { convId ->
                                                        subScreen = SubScreen.ChatThread(convId)
                                                    }
                                                },
                                                onSubmitReview = { rating, comment ->
                                                    viewModel.submitReview(item.listing.id, rating, comment)
                                                },
                                                onSubmitReport = { reason ->
                                                    viewModel.submitReport(item.listing, reason)
                                                },
                                                onDeleteOwnedListing = if (item.listing.isUserOwned) {
                                                    {
                                                        viewModel.deleteListing(item.listing.id)
                                                        subScreen = SubScreen.None
                                                    }
                                                } else null
                                            )
                                        }
                                    }

                                    is SubScreen.ChatThread -> {
                                        val conv = state.conversations.firstOrNull {
                                            it.id == activeSub.conversationId
                                        }
                                        if (conv != null) {
                                            ChatThreadScreen(
                                                conversation = conv,
                                                messages = chatMessages,
                                                strings = strings,
                                                onBack = {
                                                    viewModel.selectConversation(null)
                                                    subScreen = SubScreen.None
                                                },
                                                onSendMessage = { body ->
                                                    viewModel.sendMessage(conv, body)
                                                }
                                            )
                                        }
                                    }

                                    is SubScreen.CreateOrEditListing -> {
                                        val existing = activeSub.existingListingId?.let { id ->
                                            state.allListings.firstOrNull { it.listing.id == id }?.listing
                                        }
                                        CreateListingScreen(
                                            language = state.language,
                                            defaultLocation = state.activeLocation,
                                            liveGpsCoords = state.userCoords,
                                            defaultPhone = state.profile.phoneEt,
                                            strings = strings,
                                            existingListing = existing,
                                            isAdminMode = activeSub.isAdminMode,
                                            onRequestGpsRefresh = viewModel::refreshGpsLocation,
                                            onBack = {
                                                subScreen = if (activeSub.returnToAdmin) {
                                                    SubScreen.AdminConsole
                                                } else {
                                                    SubScreen.None
                                                }
                                            },
                                            onSubmit = { title, desc, price, cat, cond, loc, useGps, photo, phone, promoted, verified, status ->
                                                if (existing != null) {
                                                    viewModel.updateListing(
                                                        existing = existing,
                                                        title = title,
                                                        description = desc,
                                                        priceEtb = price,
                                                        category = cat,
                                                        conditionKey = cond,
                                                        location = loc,
                                                        useCurrentGps = useGps,
                                                        photoKey = photo,
                                                        phoneEt = phone,
                                                        isPromoted = promoted,
                                                        isVerified = verified,
                                                        status = status,
                                                        onUpdated = {
                                                            subScreen = if (activeSub.returnToAdmin) {
                                                                SubScreen.AdminConsole
                                                            } else {
                                                                SubScreen.None
                                                            }
                                                        }
                                                    )
                                                } else {
                                                    viewModel.createListing(
                                                        title = title,
                                                        description = desc,
                                                        priceEtb = price,
                                                        category = cat,
                                                        conditionKey = cond,
                                                        location = loc,
                                                        useCurrentGps = useGps,
                                                        photoKey = photo,
                                                        phoneEt = phone,
                                                        isPromoted = promoted,
                                                        onCreated = {
                                                            if (activeSub.returnToAdmin) {
                                                                subScreen = SubScreen.AdminConsole
                                                            } else {
                                                                subScreen = SubScreen.None
                                                                currentTab = MellaTab.STORE
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        )
                                    }

                                    SubScreen.Account -> {
                                        AccountModerationScreen(
                                            profile = state.profile,
                                            language = state.language,
                                            reports = state.reports,
                                            strings = strings,
                                            onBack = { subScreen = SubScreen.None },
                                            onSetLanguage = { viewModel.setLanguage(it) },
                                            onSaveProfile = { name, store, phone, isBiz ->
                                                viewModel.saveProfile(name, store, phone, isBiz)
                                            },
                                            onUpdateReportStatus = { id, status ->
                                                viewModel.updateReportStatus(id, status)
                                            },
                                            onOpenAdminConsole = { subScreen = SubScreen.AdminConsole }
                                        )
                                    }

                                    SubScreen.AdminConsole -> {
                                        AdminConsoleScreen(
                                            state = state,
                                            onBack = { subScreen = SubScreen.Account },
                                            onAddListing = {
                                                subScreen = SubScreen.CreateOrEditListing(
                                                    existingListingId = null,
                                                    isAdminMode = true,
                                                    returnToAdmin = true
                                                )
                                            },
                                            onEditListing = { listing ->
                                                subScreen = SubScreen.CreateOrEditListing(
                                                    existingListingId = listing.id,
                                                    isAdminMode = true,
                                                    returnToAdmin = true
                                                )
                                            },
                                            onDeleteListing = viewModel::deleteListing,
                                            onTogglePromoted = viewModel::toggleListingPromoted,
                                            onToggleStatus = viewModel::toggleListingStatus,
                                            onToggleVerified = viewModel::toggleListingVerified,
                                            onUpdateReportStatus = viewModel::updateReportStatus
                                        )
                                    }

                                    SubScreen.None -> {
                                        when (activeTab) {
                                            MellaTab.HOME -> HomeDiscoveryScreen(
                                                state = state,
                                                strings = strings,
                                                onSearchChange = viewModel::setSearchQuery,
                                                onSelectCategory = viewModel::selectCategory,
                                                onApplyFilters = viewModel::applyFilters,
                                                onResetFilters = viewModel::resetFilters,
                                                onToggleLanguage = viewModel::toggleLanguage,
                                                onOpenListing = { item ->
                                                    viewModel.selectListing(item.listing.id)
                                                    subScreen = SubScreen.ListingDetail(item.listing.id)
                                                },
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onOpenMap = { currentTab = MellaTab.MAP },
                                                onRefreshGps = {
                                                    if (state.gpsStatus == com.example.data.model.GpsStatus.PERMISSION_REQUIRED) {
                                                        startupLocationLauncher.launch(
                                                            arrayOf(
                                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                                            )
                                                        )
                                                    } else {
                                                        viewModel.refreshGpsLocation()
                                                    }
                                                },
                                                onOpenAccount = { subScreen = SubScreen.Account },
                                                onMarkNotificationsRead = viewModel::markNotificationsRead
                                            )

                                            MellaTab.MAP -> RadarMapScreen(
                                                state = state,
                                                strings = strings,
                                                onBack = { currentTab = MellaTab.HOME },
                                                onSelectLocation = viewModel::selectLocation,
                                                onSetRadiusKm = viewModel::setRadiusKm,
                                                onRequestGpsUpdate = viewModel::refreshGpsLocation,
                                                onOpenListing = { item ->
                                                    viewModel.selectListing(item.listing.id)
                                                    subScreen = SubScreen.ListingDetail(item.listing.id)
                                                },
                                                onToggleFavorite = viewModel::toggleFavorite
                                            )

                                            MellaTab.MESSAGES -> MessagesInboxScreen(
                                                conversations = state.conversations,
                                                strings = strings,
                                                onOpenConversation = { conv ->
                                                    viewModel.selectConversation(conv.id)
                                                    subScreen = SubScreen.ChatThread(conv.id)
                                                }
                                            )

                                            MellaTab.SAVED -> FavoritesScreen(
                                                favorites = state.favoriteListings,
                                                language = state.language,
                                                strings = strings,
                                                onOpenListing = { item ->
                                                    viewModel.selectListing(item.listing.id)
                                                    subScreen = SubScreen.ListingDetail(item.listing.id)
                                                },
                                                onToggleFavorite = viewModel::toggleFavorite
                                            )

                                            MellaTab.STORE -> SellerSuiteScreen(
                                                state = state,
                                                strings = strings,
                                                onSetTimeframe = viewModel::setSellerTimeframe,
                                                onCreateListing = {
                                                    subScreen = SubScreen.CreateOrEditListing(
                                                        existingListingId = null,
                                                        isAdminMode = false,
                                                        returnToAdmin = false
                                                    )
                                                },
                                                onOpenListing = { item ->
                                                    viewModel.selectListing(item.listing.id)
                                                    subScreen = SubScreen.ListingDetail(item.listing.id)
                                                },
                                                onOpenAccount = { subScreen = SubScreen.Account },
                                                onUpdateAvatar = viewModel::updateProfileAvatar,
                                                onSignOut = {
                                                    subScreen = SubScreen.None
                                                    currentTab = MellaTab.HOME
                                                    viewModel.signOut()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MellaSignInScreen(
    initialName: String,
    initialStore: String,
    initialPhone: String,
    isAmharic: Boolean,
    onToggleLanguage: () -> Unit,
    onSignIn: (displayName: String, storeName: String, phoneEt: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var store by remember(initialStore) { mutableStateOf(initialStore) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MellaBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BerryMagentaBlush,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleLanguage)
                        .testTag("signin_language_toggle")
                ) {
                    Text(
                        text = if (isAmharic) "EN" else "አማ",
                        style = MaterialTheme.typography.labelLarge,
                        color = BerryMagenta,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            AsyncImage(
                model = R.drawable.ic_mella_brand_logo,
                contentDescription = "Mella Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = if (isAmharic) "ወደ ሜላ እንኳን በደህና መጡ" else "Welcome to Mella",
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isAmharic) {
                    "በአቅራቢያዎ ያሉ እቃዎችን ለማግኘት እና መደብርዎን ለማስተዳደር ይግቡ።"
                } else {
                    "Sign in to discover nearby listings and manage your store profile."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MellaSurface,
                border = BorderStroke(1.dp, MellaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isAmharic) "ሙሉ ስም" else "Display Name") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signin_name_input")
                    )
                    OutlinedTextField(
                        value = store,
                        onValueChange = { store = it },
                        label = { Text(if (isAmharic) "የመደብር ስም" else "Store Name") },
                        leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signin_store_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(if (isAmharic) "ስልክ ቁጥር (+251)" else "Phone Number (+251)") },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signin_phone_input")
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = { onSignIn(name, store, phone) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E9B4B)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("signin_submit_button")
                    ) {
                        Text(
                            text = if (isAmharic) "ወደ ሜላ ግባ" else "Sign In to Mella",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

