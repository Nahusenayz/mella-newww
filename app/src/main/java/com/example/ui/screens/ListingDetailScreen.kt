package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ListingCategory
import com.example.data.model.ListingCondition
import com.example.data.model.ListingWithDistance
import com.example.data.model.ReviewEntity
import com.example.data.model.formatDistance
import com.example.data.model.formatEtb
import com.example.i18n.MellaCopy
import com.example.ui.components.MellaListingImage
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.EthiopianGold
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle

@Composable
fun ListingDetailScreen(
    item: ListingWithDistance,
    reviews: List<ReviewEntity>,
    language: AppLanguage,
    strings: MellaCopy,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMessageSeller: () -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onSubmitReport: (String) -> Unit,
    onEditOwnedListing: (() -> Unit)? = null,
    onDeleteOwnedListing: (() -> Unit)? = null
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val listing = item.listing
    val title = if (language == AppLanguage.AM) listing.titleAm else listing.titleEn
    val description = if (language == AppLanguage.AM) listing.descriptionAm else listing.descriptionEn
    val unit = if (language == AppLanguage.AM) listing.priceUnitAm else listing.priceUnitEn
    val category = ListingCategory.fromKey(listing.categoryKey)
    val condition = ListingCondition.fromKey(listing.conditionKey)

    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var newRating by remember { mutableIntStateOf(5) }
    var newReviewText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MellaBackground)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                ) {
                    MellaListingImage(
                        photoKey = listing.photoKey,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.94f),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("detail_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = InkPrimary
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "$title — ${formatEtb(listing.priceEtb, language)} (${listing.subCityEn}, ${listing.cityEn})\nhttps://diesel-nova-450412-f6.web.app/#listing/${listing.id}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, title))
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("detail_share_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Share listing",
                                        tint = InkPrimary
                                    )
                                }
                            }
                            if (onEditOwnedListing != null) {
                                Surface(
                                    onClick = onEditOwnedListing,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.94f),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("detail_edit_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit listing",
                                            tint = InkPrimary
                                        )
                                    }
                                }
                            }
                            if (onDeleteOwnedListing != null) {
                                Surface(
                                    onClick = onDeleteOwnedListing,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.94f),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("detail_delete_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete listing",
                                            tint = CoralAlert
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = onToggleFavorite,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.94f),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("detail_favorite_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (item.isFavorite) BerryMagenta else InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = BerryMagentaBlush,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (language == AppLanguage.AM) category.labelAm else category.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = BerryMagenta,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = MellaSurfaceSubtle,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (language == AppLanguage.AM) condition.labelAm else condition.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = EthiopianGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${String.format("%.1f", listing.ratingAvg)} (${listing.reviewCount})",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = buildString {
                            append(formatEtb(listing.priceEtb, language))
                            if (unit.isNotBlank()) append(" $unit")
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = BerryMagenta,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${if (language == AppLanguage.AM) listing.subCityAm else listing.subCityEn}, " +
                                "${if (language == AppLanguage.AM) listing.cityAm else listing.cityEn} · ${formatDistance(item.distanceKm, language)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                        if (listing.locationSource == "gps") {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = FreshEmeraldSoft,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "GPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkTeal,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (category == ListingCategory.PROPERTIES) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = FreshEmeraldSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = DarkTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.approxLocationNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkTeal
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    // Seller Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MellaSurface,
                        border = BorderStroke(1.dp, MellaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(BerryMagentaBlush)
                            ) {
                                Text(
                                    text = listing.ownerName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = BerryMagenta
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = listing.ownerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = listing.phoneEt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            if (listing.ownerVerified) {
                                VerifiedBadge(strings.verifiedSeller)
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = strings.description,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkSecondary
                    )

                    Spacer(Modifier.height(20.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${strings.reviews} (${reviews.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        TextButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.testTag("report_listing_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                tint = CoralAlert,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.reportListing, color = CoralAlert)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    // Quick Review Composer
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MellaSurface,
                        border = BorderStroke(1.dp, MellaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                (1..5).forEach { star ->
                                    IconButton(
                                        onClick = { newRating = star },
                                        modifier = Modifier.testTag("rating_star_$star")
                                    ) {
                                        Icon(
                                            imageVector = if (star <= newRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "Rate $star stars",
                                            tint = if (star <= newRating) EthiopianGold else InkMuted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = newReviewText,
                                onValueChange = { newReviewText = it },
                                placeholder = { Text(strings.writeReview) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (newReviewText.isNotBlank()) {
                                        onSubmitReview(newRating, newReviewText)
                                        newReviewText = ""
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = BerryMagenta),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("submit_review_button")
                            ) {
                                Text(strings.submitReview)
                            }
                        }
                    }
                }
            }

            items(reviews, key = { it.id }) { rev ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MellaSurface,
                    border = BorderStroke(1.dp, MellaBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 5.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rev.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = EthiopianGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = " ${rev.rating}.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = rev.comment,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                }
            }
        }

        // Bottom CTA bar
        Surface(
            color = MellaSurface,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MellaBorder),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${listing.phoneEt.filter { it.isDigit() || it == '+' }}"))
                        context.startActivity(dialIntent)
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(0.42f)
                        .height(52.dp)
                        .testTag("call_seller_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = BerryMagenta,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.callSeller, color = BerryMagenta)
                }
                Button(
                    onClick = onMessageSeller,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = BerryMagenta),
                    modifier = Modifier
                        .weight(0.58f)
                        .height(52.dp)
                        .testTag("message_seller_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mail,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.messageSeller)
                }
            }
        }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(strings.reportListing) },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    placeholder = { Text(strings.reportReasonHint) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reportReason.isNotBlank()) {
                            onSubmitReport(reportReason)
                            reportReason = ""
                            showReportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert)
                ) {
                    Text(strings.submitReport)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
