package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ETHIOPIAN_LOCATIONS
import com.example.data.model.EthiopianLocation
import com.example.data.model.ListingCategory
import com.example.data.model.ListingCondition
import com.example.data.model.ListingEntity
import com.example.data.model.formatCoordinatesShort
import com.example.data.model.isValidEthiopianPhone
import com.example.i18n.MellaCopy
import com.example.ui.components.MellaListingImage
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBackground
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.VibrantViolet

@Composable
fun CreateListingScreen(
    language: AppLanguage,
    defaultLocation: EthiopianLocation,
    liveGpsCoords: Pair<Double, Double>?,
    defaultPhone: String,
    strings: MellaCopy,
    existingListing: ListingEntity? = null,
    isAdminMode: Boolean = false,
    onRequestGpsRefresh: () -> Unit,
    onBack: () -> Unit,
    onSubmit: (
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
        status: String
    ) -> Unit
) {
    BackHandler { onBack() }

    val isEditing = existingListing != null
    var title by remember(existingListing) { mutableStateOf(existingListing?.titleEn ?: "") }
    var description by remember(existingListing) { mutableStateOf(existingListing?.descriptionEn ?: "") }
    var priceText by remember(existingListing) { mutableStateOf(existingListing?.priceEtb?.toString() ?: "") }
    var phone by remember(existingListing) { mutableStateOf(existingListing?.phoneEt ?: defaultPhone) }
    var category by remember(existingListing) {
        mutableStateOf(
            existingListing?.let { ListingCategory.fromKey(it.categoryKey) } ?: ListingCategory.PRODUCTS
        )
    }
    var condition by remember(existingListing) {
        mutableStateOf(
            existingListing?.let { ListingCondition.fromKey(it.conditionKey) } ?: ListingCondition.NEW
        )
    }
    var location by remember(existingListing) {
        mutableStateOf(
            ETHIOPIAN_LOCATIONS.firstOrNull {
                existingListing != null && it.areaEn.equals(existingListing.subCityEn, ignoreCase = true)
            } ?: defaultLocation
        )
    }
    var useCurrentGps by remember(liveGpsCoords, existingListing) {
        mutableStateOf(
            if (isEditing) existingListing?.locationSource == "gps" && liveGpsCoords != null
            else liveGpsCoords != null
        )
    }
    var photoKey by remember(existingListing) { mutableStateOf(existingListing?.photoKey ?: "coffee") }
    var isPromoted by remember(existingListing) { mutableStateOf(existingListing?.isPromoted ?: false) }
    var isVerified by remember(existingListing) { mutableStateOf(existingListing?.ownerVerified ?: true) }
    var isActive by remember(existingListing) { mutableStateOf((existingListing?.status ?: "active") == "active") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoKey = uri.toString()
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            onRequestGpsRefresh()
            useCurrentGps = true
        }
    }

    val presetPhotos = listOf("coffee" to "Coffee", "habesha" to "Fashion", "apartment" to "Property", "vehicle" to "Vehicle")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MellaBackground)
    ) {
        Surface(color = MellaSurface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("create_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = InkPrimary
                    )
                }
                Text(
                    text = if (isEditing) "Edit Listing" else strings.createListing,
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo Picker + Preview
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MellaListingImage(
                        photoKey = photoKey,
                        contentDescription = "Selected photo",
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BerryMagentaBlush),
                            modifier = Modifier.testTag("pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                tint = BerryMagenta,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.pickPhoto, color = BerryMagenta)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(presetPhotos) { (key, label) ->
                                FilterChip(
                                    selected = photoKey == key,
                                    onClick = { photoKey = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            // Automatic GPS publisher geo-tagging card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (useCurrentGps && liveGpsCoords != null) FreshEmeraldSoft else MellaSurface,
                    border = BorderStroke(
                        1.dp,
                        if (useCurrentGps && liveGpsCoords != null) FreshEmerald else MellaBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GpsFixed,
                                    contentDescription = null,
                                    tint = if (liveGpsCoords != null) FreshEmerald else BerryMagenta,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (liveGpsCoords != null) "Auto-tag my real-time GPS"
                                        else "Tag my real-time GPS",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (liveGpsCoords != null) {
                                            "Live fix: ${formatCoordinatesShort(liveGpsCoords.first, liveGpsCoords.second)}"
                                        } else {
                                            "GPS not locked yet — tap below or pick area"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (liveGpsCoords != null) DarkTeal else InkSecondary
                                    )
                                }
                            }
                            if (liveGpsCoords != null) {
                                Switch(
                                    checked = useCurrentGps,
                                    onCheckedChange = { useCurrentGps = it },
                                    modifier = Modifier.testTag("create_gps_switch")
                                )
                            }
                        }
                        if (liveGpsCoords == null) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    gpsPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_request_gps_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = BerryMagenta,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Detect my location automatically", color = BerryMagenta)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text(strings.listingTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_title_input")
                )
            }

            item {
                Text(
                    text = strings.categories,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ListingCategory.entries.filter { it != ListingCategory.ALL }) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(if (language == AppLanguage.AM) cat.labelAm else cat.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BerryMagentaBlush,
                                selectedLabelColor = BerryMagenta
                            )
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { input -> priceText = input.filter { it.isDigit() }; errorMsg = null },
                        label = { Text(strings.priceEtbLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_price_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = { Text(strings.phoneLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_phone_input")
                    )
                }
            }

            item {
                Text(
                    text = strings.conditionLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ListingCondition.entries) { cond ->
                        FilterChip(
                            selected = condition == cond,
                            onClick = { condition = cond },
                            label = { Text(if (language == AppLanguage.AM) cond.labelAm else cond.labelEn) }
                        )
                    }
                }
            }

            if (!useCurrentGps || liveGpsCoords == null) {
                item {
                    Text(
                        text = strings.locationLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ETHIOPIAN_LOCATIONS) { loc ->
                            FilterChip(
                                selected = location.id == loc.id,
                                onClick = { location = loc },
                                label = { Text(loc.displayName(language)) }
                            )
                        }
                    }
                }
            }

            if (category == ListingCategory.PROPERTIES) {
                item {
                    Surface(color = FreshEmeraldSoft, shape = RoundedCornerShape(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = DarkTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.approxLocationNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkTeal
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; errorMsg = null },
                    label = { Text(strings.listingDescLabel) },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_desc_input")
                )
            }

            if (isAdminMode || isEditing) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MellaSurface,
                        border = BorderStroke(1.dp, MellaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "Admin Controls",
                                style = MaterialTheme.typography.titleSmall,
                                color = VibrantViolet,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Featured / Promoted", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = isPromoted, onCheckedChange = { isPromoted = it })
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Verified seller badge", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = isVerified, onCheckedChange = { isVerified = it })
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Live in public feed", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = isActive, onCheckedChange = { isActive = it })
                            }
                        }
                    }
                }
            }

            if (errorMsg != null) {
                item {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert
                    )
                }
            }
        }

        Surface(
            color = MellaSurface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MellaBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    val price = priceText.toLongOrNull() ?: 0L
                    when {
                        title.trim().length < 3 -> errorMsg = "Please enter a clear listing title (3+ characters)."
                        price <= 0L -> errorMsg = "Please enter a valid price in ETB."
                        !isValidEthiopianPhone(phone) -> errorMsg = "Enter a valid Ethiopian mobile number (+251 9XX XXX XXX)."
                        description.trim().length < 10 -> errorMsg = "Please add a short description (10+ characters)."
                        else -> onSubmit(
                            title,
                            description,
                            price,
                            category,
                            condition.key,
                            location,
                            useCurrentGps && liveGpsCoords != null,
                            photoKey,
                            phone,
                            isPromoted,
                            isVerified,
                            if (isActive) "active" else "paused"
                        )
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = VibrantViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(52.dp)
                    .testTag("publish_listing_button")
            ) {
                Text(
                    if (isEditing) "Save Updates" else strings.publishListing,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
