package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ListingCategory
import com.example.data.model.ListingEntity
import com.example.data.model.ListingWithDistance
import com.example.data.model.ReportEntity
import com.example.data.model.ReportStatus
import com.example.data.model.formatCoordinatesShort
import com.example.data.model.formatEtb
import com.example.ui.MellaUiState
import com.example.ui.components.MellaListingImage
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertSoft
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.EthiopianGold
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle
import com.example.ui.theme.VibrantViolet
import com.example.ui.theme.VibrantVioletSoft

@Composable
fun AdminConsoleScreen(
    state: MellaUiState,
    onBack: () -> Unit,
    onAddListing: () -> Unit,
    onEditListing: (ListingEntity) -> Unit,
    onDeleteListing: (String) -> Unit,
    onTogglePromoted: (ListingEntity) -> Unit,
    onToggleStatus: (ListingEntity) -> Unit,
    onToggleVerified: (ListingEntity) -> Unit,
    onUpdateReportStatus: (String, String) -> Unit
) {
    BackHandler { onBack() }

    var activeSection by remember { mutableIntStateOf(0) } // 0 = Listings, 1 = Reports
    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf(ListingCategory.ALL) }
    var pendingDelete by remember { mutableStateOf<ListingEntity?>(null) }

    val allItems = state.allListings
    val featuredCount = allItems.count { it.listing.isPromoted }
    val gpsCount = allItems.count { it.listing.locationSource == "gps" }
    val pendingReportsCount = state.reports.count { it.status == ReportStatus.PENDING.key }

    val filtered = remember(allItems, search, categoryFilter) {
        val q = search.trim().lowercase()
        allItems.filter { item ->
            val l = item.listing
            val matchesCat = categoryFilter == ListingCategory.ALL || l.categoryKey == categoryFilter.key
            val matchesSearch = q.isEmpty() ||
                l.titleEn.lowercase().contains(q) ||
                l.ownerName.lowercase().contains(q) ||
                l.subCityEn.lowercase().contains(q)
            matchesCat && matchesSearch
        }
    }

    Scaffold(
        containerColor = MellaBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddListing,
                containerColor = VibrantViolet,
                contentColor = Color.White,
                modifier = Modifier.testTag("admin_add_listing_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add new listing")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Top bar with LIVE indicator
            Surface(color = MellaSurface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = InkPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.language == AppLanguage.AM) "የአስተዳዳሪ ማዕከል" else "Admin Console",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(FreshEmerald)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Real-time reactive database • Live updates",
                                style = MaterialTheme.typography.labelSmall,
                                color = FreshEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live KPI strip
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AdminKpiCard(DeepIndigo, "${allItems.size}", "Total", Modifier.weight(1f))
                        AdminKpiCard(VibrantViolet, "$featuredCount", "Featured", Modifier.weight(1f))
                        AdminKpiCard(DarkTeal, "$gpsCount", "GPS Tag", Modifier.weight(1f))
                        AdminKpiCard(
                            if (pendingReportsCount > 0) CoralAlert else FreshEmerald,
                            "$pendingReportsCount",
                            "Reports",
                            Modifier.weight(1f)
                        )
                    }
                }

                // Segmented section selector
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = activeSection == 0,
                            onClick = { activeSection = 0 },
                            label = { Text("Listings (${allItems.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VibrantVioletSoft,
                                selectedLabelColor = VibrantViolet
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_tab_listings")
                        )
                        FilterChip(
                            selected = activeSection == 1,
                            onClick = { activeSection = 1 },
                            label = { Text("Reports (${state.reports.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralAlertSoft,
                                selectedLabelColor = CoralAlert
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_tab_reports")
                        )
                    }
                }

                if (activeSection == 0) {
                    item {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search title, seller, or area...", color = InkMuted) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = InkMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MellaSurface,
                                unfocusedContainerColor = MellaSurface,
                                focusedBorderColor = VibrantViolet,
                                unfocusedBorderColor = MellaBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_search_input")
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ListingCategory.entries, key = { it.key }) { cat ->
                                FilterChip(
                                    selected = categoryFilter == cat,
                                    onClick = { categoryFilter = cat },
                                    label = { Text(if (state.language == AppLanguage.AM) cat.labelAm else cat.labelEn) }
                                )
                            }
                        }
                    }

                    items(filtered, key = { it.listing.id }) { item ->
                        AdminListingRow(
                            item = item,
                            language = state.language,
                            onEdit = { onEditListing(item.listing) },
                            onDelete = { pendingDelete = item.listing },
                            onTogglePromoted = { onTogglePromoted(item.listing) },
                            onToggleStatus = { onToggleStatus(item.listing) },
                            onToggleVerified = { onToggleVerified(item.listing) }
                        )
                    }
                } else {
                    if (state.reports.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MellaSurface,
                                border = BorderStroke(1.dp, MellaBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No moderation reports submitted yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(state.reports, key = { it.id }) { report ->
                            AdminReportCard(
                                report = report,
                                onResolve = { onUpdateReportStatus(report.id, ReportStatus.RESOLVED.key) },
                                onDismiss = { onUpdateReportStatus(report.id, ReportStatus.DISMISSED.key) },
                                onDeleteListing = {
                                    allItems.firstOrNull { it.listing.id == report.listingId }?.listing?.let {
                                        pendingDelete = it
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete listing?") },
            text = { Text("This immediately removes \"${target.titleEn}\" from Discovery, Radar Map, Favorites, and Store.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteListing(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
                    modifier = Modifier.testTag("admin_confirm_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(bg: Color, value: String, label: String, modifier: Modifier = Modifier) {
    Surface(color = bg, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AdminListingRow(
    item: ListingWithDistance,
    language: AppLanguage,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePromoted: () -> Unit,
    onToggleStatus: () -> Unit,
    onToggleVerified: () -> Unit
) {
    val l = item.listing
    val isActive = l.status == "active"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MellaSurface,
        border = BorderStroke(1.dp, if (isActive) MellaBorder else CoralAlert.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_listing_${l.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MellaListingImage(
                    photoKey = l.photoKey,
                    contentDescription = l.titleEn,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (language == AppLanguage.AM) l.titleAm else l.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = if (isActive) FreshEmeraldSoft else CoralAlertSoft,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (isActive) "LIVE" else "PAUSED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) DarkTeal else CoralAlert,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${formatEtb(l.priceEtb, language)} • ${l.ownerName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BerryMagenta
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (l.locationSource == "gps") {
                            Icon(
                                imageVector = Icons.Filled.GpsFixed,
                                contentDescription = "GPS tagged",
                                tint = FreshEmerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                        }
                        Text(
                            text = "${l.subCityEn} (${formatCoordinatesShort(l.approxLat, l.approxLng)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MellaSurfaceSubtle)
                    .padding(horizontal = 4.dp)
            ) {
                IconButton(
                    onClick = onTogglePromoted,
                    modifier = Modifier.testTag("admin_feature_${l.id}")
                ) {
                    Icon(
                        imageVector = if (l.isPromoted) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Toggle featured",
                        tint = if (l.isPromoted) EthiopianGold else InkMuted
                    )
                }
                IconButton(
                    onClick = onToggleVerified,
                    modifier = Modifier.testTag("admin_verify_${l.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Toggle seller verification",
                        tint = if (l.ownerVerified) FreshEmerald else InkMuted
                    )
                }
                IconButton(
                    onClick = onToggleStatus,
                    modifier = Modifier.testTag("admin_status_${l.id}")
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle,
                        contentDescription = "Toggle active or paused",
                        tint = if (isActive) DarkTeal else BerryMagenta
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("admin_edit_${l.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit listing",
                        tint = VibrantViolet
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("admin_delete_${l.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete listing",
                        tint = CoralAlert
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminReportCard(
    report: ReportEntity,
    onResolve: () -> Unit,
    onDismiss: () -> Unit,
    onDeleteListing: () -> Unit
) {
    val isPending = report.status == ReportStatus.PENDING.key
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MellaSurface,
        border = BorderStroke(1.dp, MellaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = report.listingTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                Surface(
                    color = if (isPending) CoralAlertSoft else FreshEmeraldSoft,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = report.status.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPending) CoralAlert else DarkTeal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(text = report.reason, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            Text(
                text = "Reported by ${report.reporterName}",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
            if (isPending) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Dismiss")
                    }
                    Button(
                        onClick = onResolve,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Resolve")
                    }
                    IconButton(onClick = onDeleteListing) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete reported listing", tint = CoralAlert)
                    }
                }
            }
        }
    }
}
