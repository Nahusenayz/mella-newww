package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.GpsStatus
import com.example.data.model.ListingCategory
import com.example.data.model.ListingWithDistance
import com.example.data.model.SortOrder
import com.example.data.model.formatCoordinatesShort
import com.example.i18n.MellaCopy
import com.example.ui.MellaUiState
import com.example.ui.components.CategoryRingStrip
import com.example.ui.components.DiscoveryListingCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.VoiceSearchSheet
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDiscoveryScreen(
    state: MellaUiState,
    strings: MellaCopy,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ListingCategory) -> Unit,
    onApplyFilters: (SortOrder, Long?, Int) -> Unit,
    onResetFilters: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenListing: (ListingWithDistance) -> Unit,
    onToggleFavorite: (ListingWithDistance) -> Unit,
    onOpenMap: () -> Unit,
    onRefreshGps: () -> Unit,
    onOpenAccount: () -> Unit,
    onMarkNotificationsRead: () -> Unit
) {
    val context = LocalContext.current
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showVoiceSearchSheet by remember { mutableStateOf(false) }
    val unreadNotifs = state.notifications.count { !it.isRead }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showVoiceSearchSheet = true
        } else {
            Toast.makeText(context, strings.micPermissionNeeded, Toast.LENGTH_LONG).show()
        }
    }

    val onVoiceSearchClick = {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            showVoiceSearchSheet = true
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val cityTitle = state.resolvedPlaceShort?.takeIf { it.isNotBlank() }
        ?: if (state.language == AppLanguage.AM) {
            state.activeLocation.areaAm
        } else {
            state.activeLocation.areaEn
        }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MellaBackground),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Header Mella brand icon, greeting, EN/አማ pill, notification bell
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenAccount() }
                        .padding(end = 8.dp)
                        .testTag("header_profile_button")
                ) {
                    AsyncImage(
                        model = R.drawable.ic_mella_brand_logo,
                        contentDescription = "Mella logo",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "${strings.greetingPrefix}, ${state.profile.displayName}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkSecondary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(50),
                        color = MellaSurface,
                        border = BorderStroke(1.dp, MellaBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("language_toggle_button")
                    ) {
                        Text(
                            text = if (state.language == AppLanguage.EN) "አማ" else "EN",
                            style = MaterialTheme.typography.labelMedium,
                            color = BerryMagenta,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { showNotificationsSheet = true },
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        Box {
                            Icon(
                                imageVector = if (unreadNotifs > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                contentDescription = strings.notificationsTitle,
                                tint = InkPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            if (unreadNotifs > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(BerryMagenta)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bold Discover headline + live Ethiopia GPS status pill
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text(
                    text = "${strings.discoverPrefix} $cityTitle",
                    style = MaterialTheme.typography.displaySmall,
                    color = InkPrimary
                )
                Spacer(Modifier.height(6.dp))
                val (pillBg, pillFg, pillText) = when (state.gpsStatus) {
                    GpsStatus.LOCKED_ETHIOPIA -> Triple(
                        FreshEmeraldSoft,
                        DarkTeal,
                        "GPS Live · ${state.resolvedPlaceFull ?: state.userCoords?.let { formatCoordinatesShort(it.first, it.second) } ?: ""} • ${state.radarListings.size} nearby"
                    )
                    GpsStatus.OUTSIDE_ETHIOPIA -> Triple(
                        BerryMagentaBlush,
                        BerryMagenta,
                        if (state.resolvedPlaceFull != null) {
                            "GPS: ${state.resolvedPlaceFull} (outside Ethiopia)"
                        } else {
                            "GPS outside Ethiopia • Viewing ${state.activeLocation.areaEn}"
                        }
                    )
                    GpsStatus.SEARCHING -> Triple(
                        MellaSurfaceSubtle,
                        InkSecondary,
                        "Acquiring live GPS signal..."
                    )
                    GpsStatus.GPS_DISABLED -> Triple(
                        BerryMagentaBlush,
                        BerryMagenta,
                        "Turn on device GPS • Tap to retry"
                    )
                    GpsStatus.PERMISSION_REQUIRED -> Triple(
                        MellaSurfaceSubtle,
                        InkSecondary,
                        "Tap to enable live GPS nearby search"
                    )
                }
                Surface(
                    onClick = onRefreshGps,
                    color = pillBg,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_gps_status_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (state.gpsStatus == GpsStatus.LOCKED_ETHIOPIA) {
                                Icons.Filled.GpsFixed
                            } else {
                                Icons.Filled.MyLocation
                            },
                            contentDescription = "Live GPS status",
                            tint = if (state.gpsStatus == GpsStatus.LOCKED_ETHIOPIA) FreshEmerald else pillFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelSmall,
                            color = pillFg,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Rounded search bar + Berry Magenta filter button (Attachment 2 signature)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = InkMuted
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        tint = InkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onVoiceSearchClick,
                                modifier = Modifier.testTag("voice_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = strings.voiceSearch,
                                    tint = BerryMagenta,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MellaSurface,
                        unfocusedContainerColor = MellaSurface,
                        focusedBorderColor = BerryMagenta,
                        unfocusedBorderColor = MellaBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_search_input")
                )
                Spacer(Modifier.width(10.dp))
                Surface(
                    onClick = { showFilterSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    color = BerryMagenta,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("open_filters_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = strings.filterTitle,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Circular Category Rings
        item {
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)) {
                Text(
                    text = strings.categories,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                CategoryRingStrip(
                    selectedCategory = state.selectedCategory,
                    language = state.language,
                    onSelect = onSelectCategory
                )
            }
        }

        // Sort header row + See All (switches to map radar)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)
            ) {
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSortMenu = true }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("sort_dropdown_button")
                    ) {
                        Text(
                            text = if (state.language == AppLanguage.AM) state.sortOrder.labelAm else state.sortOrder.labelEn,
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = strings.sortBy,
                            tint = InkPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(if (state.language == AppLanguage.AM) order.labelAm else order.labelEn)
                                },
                                onClick = {
                                    onApplyFilters(order, state.maxPriceEtb, state.radiusKm)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onOpenMap,
                    modifier = Modifier.testTag("see_all_radar_button")
                ) {
                    Text(
                        text = strings.seeAll,
                        style = MaterialTheme.typography.labelLarge,
                        color = BerryMagenta
                    )
                }
            }
        }

        if (state.filteredListings.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.SearchOff,
                    title = strings.noListingsTitle,
                    subtitle = strings.noListingsSubtitle,
                    action = {
                        OutlinedButton(
                            onClick = onResetFilters,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("reset_filters_empty_button")
                        ) {
                            Text(strings.resetFilters, color = BerryMagenta)
                        }
                    }
                )
            }
        } else {
            val rows = state.filteredListings.chunked(2)
            items(rows, key = { pair -> pair.joinToString("_") { it.listing.id } }) { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    DiscoveryListingCard(
                        item = pair[0],
                        language = state.language,
                        onClick = { onOpenListing(pair[0]) },
                        onToggleFavorite = { onToggleFavorite(pair[0]) },
                        modifier = Modifier.weight(1f)
                    )
                    if (pair.size > 1) {
                        DiscoveryListingCard(
                            item = pair[1],
                            language = state.language,
                            onClick = { onOpenListing(pair[1]) },
                            onToggleFavorite = { onToggleFavorite(pair[1]) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var tempSort by remember { mutableStateOf(state.sortOrder) }
        var tempRadius by remember { mutableFloatStateOf(state.radiusKm.toFloat()) }
        var tempMaxPriceText by remember { mutableStateOf(state.maxPriceEtb?.toString() ?: "") }

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = MellaSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = strings.filterTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.sortBy,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SortOrder.entries.take(2).forEach { order ->
                        FilterChip(
                            selected = tempSort == order,
                            onClick = { tempSort = order },
                            label = { Text(if (state.language == AppLanguage.AM) order.labelAm else order.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BerryMagentaBlush,
                                selectedLabelColor = BerryMagenta
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SortOrder.entries.drop(2).forEach { order ->
                        FilterChip(
                            selected = tempSort == order,
                            onClick = { tempSort = order },
                            label = { Text(if (state.language == AppLanguage.AM) order.labelAm else order.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BerryMagentaBlush,
                                selectedLabelColor = BerryMagenta
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "${strings.radiusKmLabel}: ${tempRadius.roundToInt()} km",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary
                )
                Slider(
                    value = tempRadius,
                    onValueChange = { tempRadius = it },
                    valueRange = 2f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = BerryMagenta,
                        activeTrackColor = BerryMagenta
                    )
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = tempMaxPriceText,
                    onValueChange = { input -> tempMaxPriceText = input.filter { it.isDigit() } },
                    label = { Text(strings.maxPriceEtb) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = {
                            onResetFilters()
                            showFilterSheet = false
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(strings.resetFilters, color = InkPrimary)
                    }
                    Button(
                        onClick = {
                            onApplyFilters(
                                tempSort,
                                tempMaxPriceText.toLongOrNull()?.takeIf { it > 0 },
                                tempRadius.roundToInt()
                            )
                            showFilterSheet = false
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = BerryMagenta),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("apply_filters_button")
                    ) {
                        Text(strings.applyFilters)
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            sheetState = sheetState,
            containerColor = MellaSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.notificationsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary
                    )
                    TextButton(onClick = { onMarkNotificationsRead() }) {
                        Text(strings.markAllRead, color = BerryMagenta)
                    }
                }
                Spacer(Modifier.height(8.dp))
                state.notifications.forEach { notif ->
                    Surface(
                        color = if (notif.isRead) MellaSurfaceSubtle else BerryMagentaBlush.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (state.language == AppLanguage.AM) notif.titleAm else notif.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (state.language == AppLanguage.AM) notif.bodyAm else notif.bodyEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showVoiceSearchSheet) {
        VoiceSearchSheet(
            initialLanguage = state.language,
            strings = strings,
            onResult = { spoken -> onSearchChange(spoken) },
            onDismiss = { showVoiceSearchSheet = false }
        )
    }
}
