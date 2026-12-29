package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.ListingWithDistance
import com.example.data.model.SellerTimeframe
import com.example.data.model.formatEtb
import com.example.i18n.MellaCopy
import com.example.ui.MellaUiState
import com.example.ui.components.SellerGridCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle
import com.example.ui.theme.VibrantViolet
import com.example.ui.theme.VibrantVioletSoft
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Combined Profile & Seller Store Hub:
 * - Profile card with photo picker (zero-permission Android Photo Picker), verified badge,
 *   account/admin settings shortcut, and Log Out action with confirmation dialog.
 * - Full Store analytics trio (Deep Indigo, Dark Teal, Vibrant Violet), Earnings card with
 *   mini bar chart, Create Listing button, History rows, and expandable "My Listings" scrim grid.
 */
@Composable
fun SellerSuiteScreen(
    state: MellaUiState,
    strings: MellaCopy,
    onSetTimeframe: (SellerTimeframe) -> Unit,
    onCreateListing: () -> Unit,
    onOpenListing: (ListingWithDistance) -> Unit,
    onOpenAccount: () -> Unit,
    onUpdateAvatar: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showTimeframeMenu by remember { mutableStateOf(false) }
    var expandMyProducts by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val isAmharic = state.language == AppLanguage.AM

    // Copy the picked image into internal app storage so it persists across restarts on API 23+.
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val persistedUri = withContext(Dispatchers.IO) {
                    runCatching {
                        val dest = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (dest.exists() && dest.length() > 0L) Uri.fromFile(dest).toString() else uri.toString()
                    }.getOrDefault(uri.toString())
                }
                onUpdateAvatar(persistedUri)
            }
        }
    }

    val txSuccessRate = if (state.sellerTimeframe == SellerTimeframe.MONTHLY) "97.7%" else "98.4%"
    val txCount = if (state.sellerTimeframe == SellerTimeframe.MONTHLY) "142" else "38"
    val feedbackScore = if (state.sellerTimeframe == SellerTimeframe.MONTHLY) "92.4%" else "94.1%"
    val totalBalance = state.transactions.sumOf { it.amountEtb } + 148_400L
    val periodEarning = if (state.sellerTimeframe == SellerTimeframe.MONTHLY) {
        state.transactions.sumOf { it.amountEtb }
    } else {
        state.transactions.take(2).sumOf { it.amountEtb }
    }
    val chartBars = if (state.sellerTimeframe == SellerTimeframe.MONTHLY) {
        listOf(0.45f, 0.85f, 0.35f, 0.62f, 0.3f, 0.72f, 0.96f)
    } else {
        listOf(0.55f, 0.42f, 0.88f, 0.64f, 0.76f, 0.50f, 0.92f)
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                Text(
                    text = if (isAmharic) "ከመለያ መውጣት" else "Log Out of Mella?",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = if (isAmharic) {
                        "እንደገና መግባት ይችላሉ፤ የተቀመጡ ማስታወቂያዎችዎ እና መረጃዎችዎ ደህና ሆነው ይቆያሉ።"
                    } else {
                        "You can sign back in anytime. Your saved listings and store settings stay intact."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text(if (isAmharic) "ውጣ" else "Log Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(if (isAmharic) "ይቅር" else "Cancel", color = InkSecondary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MellaBackground),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Screen Title Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp)
            ) {
                Text(
                    text = if (isAmharic) "መገለጫ እና መደብር" else "PROFILE & STORE",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${strings.sellerGreetingPrefix}, ${state.profile.displayName.ifBlank { state.profile.storeName }}",
                    style = MaterialTheme.typography.displaySmall,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Profile Card with avatar picker, identity details, settings/admin & log out
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MellaSurface,
                border = BorderStroke(1.dp, MellaBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("profile_avatar_picker")
                        ) {
                            if (state.profile.avatarUri.isNotBlank()) {
                                AsyncImage(
                                    model = state.profile.avatarUri,
                                    contentDescription = if (isAmharic) "የመገለጫ ፎቶ" else "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .border(2.dp, VibrantViolet.copy(alpha = 0.35f), CircleShape)
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(VibrantVioletSoft)
                                        .border(2.dp, VibrantViolet.copy(alpha = 0.28f), CircleShape)
                                ) {
                                    Text(
                                        text = state.profile.displayName
                                            .ifBlank { state.profile.storeName }
                                            .take(1)
                                            .uppercase(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = VibrantViolet,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(VibrantViolet)
                                    .border(2.dp, Color.White, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = if (isAmharic) "የመገለጫ ፎቶ ጨምር" else "Add profile photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.profile.displayName.ifBlank { state.profile.storeName },
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = VibrantViolet,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = state.profile.storeName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (state.profile.phoneEt.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Phone,
                                        contentDescription = null,
                                        tint = InkMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = state.profile.phoneEt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (state.profile.isVerified) {
                                Spacer(Modifier.height(6.dp))
                                VerifiedBadge(label = strings.verifiedSeller)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    TextButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("change_profile_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = VibrantViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.profile.avatarUri.isBlank()) {
                                if (isAmharic) "የመገለጫ ፎቶ ጨምር" else "Add Profile Photo"
                            } else {
                                if (isAmharic) "የመገለጫ ፎቶ ቀይር" else "Change Profile Photo"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = VibrantViolet
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onOpenAccount,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MellaBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("seller_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isAmharic) "ቅንብሮች" else "Settings",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { showSignOutDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = CoralAlert,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isAmharic) "ውጣ" else "Log Out",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralAlert,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Analytics section header + timeframe selector
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = strings.analytics,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showTimeframeMenu = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("seller_timeframe_button")
                    ) {
                        Text(
                            text = if (isAmharic) state.sellerTimeframe.labelAm else state.sellerTimeframe.labelEn,
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showTimeframeMenu,
                        onDismissRequest = { showTimeframeMenu = false }
                    ) {
                        SellerTimeframe.entries.forEach { tf ->
                            DropdownMenuItem(
                                text = { Text(if (isAmharic) tf.labelAm else tf.labelEn) },
                                onClick = {
                                    onSetTimeframe(tf)
                                    showTimeframeMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Jewel-toned Analytics Trio
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                JewelMetricCard(
                    bg = DeepIndigo,
                    value = txSuccessRate,
                    subValue = txCount,
                    label = strings.transactionsSuccess,
                    positiveTrend = true,
                    progress = 0.88f,
                    progressColor = BerryMagenta,
                    modifier = Modifier.weight(1f)
                )
                JewelMetricCard(
                    bg = DarkTeal,
                    value = "90%",
                    subValue = strings.avgResponse,
                    label = strings.responseRate,
                    positiveTrend = false,
                    progress = 0.62f,
                    progressColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
                JewelMetricCard(
                    bg = VibrantViolet,
                    value = feedbackScore,
                    subValue = "${state.myListings.sumOf { it.listing.reviewCount }}",
                    label = strings.happyFeedbacks,
                    positiveTrend = true,
                    progress = 0.80f,
                    progressColor = BerryMagenta,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Earnings card with mini bar chart
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MellaSurface,
                border = BorderStroke(1.dp, MellaBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.earnings,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.totalBalance,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                        Text(
                            text = formatEtb(totalBalance, state.language),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MellaSurfaceSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column {
                                Text(
                                    text = strings.earningThisPeriod,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VibrantViolet
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = formatEtb(periodEarning, state.language),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .width(104.dp)
                                    .height(48.dp)
                            ) {
                                val count = chartBars.size
                                val barW = size.width / (count * 2f)
                                chartBars.forEachIndexed { idx, frac ->
                                    val barH = size.height * frac
                                    val x = idx * (barW * 2f) + barW * 0.4f
                                    drawRoundRect(
                                        color = if (idx == count - 1) VibrantViolet else VibrantViolet.copy(alpha = 0.72f),
                                        topLeft = Offset(x, size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Create Listing primary action button
        item {
            Button(
                onClick = onCreateListing,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VibrantViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp)
                    .testTag("create_listing_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(strings.createListing, style = MaterialTheme.typography.labelLarge)
            }
        }

        // History section
        item {
            Text(
                text = strings.history,
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
            )
        }
        items(state.transactions, key = { it.id }) { tx ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${tx.title} · ${tx.buyerName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = VibrantViolet,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tx.dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Text(
                    text = formatEtb(tx.amountEtb, state.language),
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Expandable "My Listings" scrim photo grid
        item {
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MellaSurface,
                border = BorderStroke(1.dp, MellaBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MellaBorder)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { expandMyProducts = !expandMyProducts }
                            .padding(vertical = 4.dp)
                            .testTag("toggle_my_listings_grid")
                    ) {
                        Column {
                            Text(
                                text = strings.myListings,
                                style = MaterialTheme.typography.headlineSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = "${strings.overviewPrefix} ${state.myListings.size} ${strings.myListings.lowercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Surface(
                            color = VibrantVioletSoft,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${state.myListings.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = VibrantViolet,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    val displayList = if (expandMyProducts) state.myListings else state.myListings.take(4)
                    val rows = displayList.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            SellerGridCard(
                                item = pair[0],
                                language = state.language,
                                onClick = { onOpenListing(pair[0]) },
                                modifier = Modifier.weight(1f)
                            )
                            if (pair.size > 1) {
                                SellerGridCard(
                                    item = pair[1],
                                    language = state.language,
                                    onClick = { onOpenListing(pair[1]) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JewelMetricCard(
    bg: Color,
    value: String,
    subValue: String,
    label: String,
    positiveTrend: Boolean,
    progress: Float,
    progressColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.height(138.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = if (positiveTrend) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                        contentDescription = null,
                        tint = if (positiveTrend) FreshEmerald else CoralAlert,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(progressColor)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
