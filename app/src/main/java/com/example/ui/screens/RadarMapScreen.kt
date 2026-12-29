package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ETHIOPIAN_LOCATIONS
import com.example.data.model.EthiopianLocation
import com.example.data.model.ListingWithDistance
import com.example.data.model.formatDistance
import com.example.data.model.formatEtb
import com.example.i18n.MellaCopy
import com.example.ui.MellaUiState
import com.example.ui.components.MellaListingImage
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.BerryRadarRing
import com.example.ui.theme.EthiopianGold
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MapLand
import com.example.ui.theme.MapPark
import com.example.ui.theme.MapRoadMajor
import com.example.ui.theme.MapRoadMinor
import com.example.ui.theme.MapWater
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle
import com.example.ui.theme.VibrantViolet
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive nearby discovery radar map directly inspired by Attachment 2's concentric radar UI.
 * Uses stylized Addis Ababa street canvas + animated dashed radar rings + real GPS/manual city picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarMapScreen(
    state: MellaUiState,
    strings: MellaCopy,
    onBack: () -> Unit,
    onSelectLocation: (EthiopianLocation) -> Unit,
    onSetRadiusKm: (Int) -> Unit,
    onRequestGpsUpdate: () -> Unit,
    onOpenListing: (ListingWithDistance) -> Unit,
    onToggleFavorite: (ListingWithDistance) -> Unit
) {
    var showLocationSheet by remember { mutableStateOf(false) }
    var selectedPin by remember { mutableStateOf<ListingWithDistance?>(null) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            onRequestGpsUpdate()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "radar_pulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MapLand)
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val centerPx = Offset(widthPx / 2f, heightPx / 2f) + panOffset
        val maxRadarPx = minOf(widthPx, heightPx) * 0.44f

        // Stylized street map + concentric pulsing radar rings
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val next = panOffset + dragAmount
                        panOffset = Offset(
                            x = next.x.coerceIn(-widthPx * 0.3f, widthPx * 0.3f),
                            y = next.y.coerceIn(-heightPx * 0.25f, heightPx * 0.25f)
                        )
                    }
                }
                .clickable { selectedPin = null }
        ) {
            val ox = panOffset.x
            val oy = panOffset.y

            // Park zones
            drawRoundRect(
                color = MapPark,
                topLeft = Offset(size.width * 0.08f + ox, size.height * 0.22f + oy),
                size = Size(size.width * 0.26f, size.height * 0.14f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f, 28f)
            )
            drawRoundRect(
                color = MapPark,
                topLeft = Offset(size.width * 0.65f + ox, size.height * 0.56f + oy),
                size = Size(size.width * 0.28f, size.height * 0.17f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(32f, 32f)
            )
            // Subtle water stream
            drawLine(
                color = MapWater,
                start = Offset(0f + ox, size.height * 0.72f + oy),
                end = Offset(size.width + ox, size.height * 0.48f + oy),
                strokeWidth = 28f
            )

            // Minor neighborhood roads
            for (i in 0..8) {
                val y = size.height * (0.1f + i * 0.1f) + oy
                drawLine(
                    color = MapRoadMinor,
                    start = Offset(-120f + ox, y),
                    end = Offset(size.width + 120f + ox, y + 36f),
                    strokeWidth = 8f
                )
            }
            for (j in 0..6) {
                val x = size.width * (0.08f + j * 0.15f) + ox
                drawLine(
                    color = MapRoadMinor,
                    start = Offset(x, -120f + oy),
                    end = Offset(x - 42f, size.height + 120f + oy),
                    strokeWidth = 8f
                )
            }

            // Major arterial boulevards
            drawLine(
                color = MapRoadMajor,
                start = Offset(-100f + ox, size.height * 0.42f + oy),
                end = Offset(size.width + 100f + ox, size.height * 0.31f + oy),
                strokeWidth = 22f
            )
            drawLine(
                color = MapRoadMajor,
                start = Offset(size.width * 0.38f + ox, -100f + oy),
                end = Offset(size.width * 0.56f + ox, size.height + 100f + oy),
                strokeWidth = 20f
            )
            drawLine(
                color = MapRoadMajor,
                start = Offset(-80f + ox, size.height * 0.64f + oy),
                end = Offset(size.width + 80f + ox, size.height * 0.76f + oy),
                strokeWidth = 16f
            )

            // Concentric shaded radar rings (Attachment 2 style)
            val center = Offset(size.width / 2f + ox, size.height / 2f + oy)
            val radii = listOf(0.32f, 0.56f, 0.78f, 1.0f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)

            drawCircle(
                color = BerryMagenta.copy(alpha = 0.18f),
                radius = maxRadarPx * 0.42f,
                center = center
            )
            // Pulsing wave
            drawCircle(
                color = BerryMagenta.copy(alpha = (1f - pulseProgress) * 0.24f),
                radius = maxRadarPx * (0.28f + pulseProgress * 0.72f),
                center = center,
                style = Stroke(width = 4f)
            )
            radii.forEach { factor ->
                drawCircle(
                    color = BerryRadarRing.copy(alpha = 0.65f),
                    radius = maxRadarPx * factor,
                    center = center,
                    style = Stroke(width = 2.5f, pathEffect = dash)
                )
            }
        }

        // Center user avatar pin
        val avatarSizePx = with(density) { 64.dp.toPx() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (centerPx.x - avatarSizePx / 2f).roundToInt(),
                        (centerPx.y - avatarSizePx / 2f).roundToInt()
                    )
                }
                .size(64.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(BerryMagenta)
                .border(3.dp, Color.White, CircleShape)
        ) {
            Text(
                text = state.profile.displayName.take(1).uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        // Circular nearby listing pins arranged organically by distance & deterministic angle
        val pinSizePx = with(density) { 52.dp.toPx() }
        state.radarListings.forEachIndexed { index, item ->
            val angleDeg = (index * 62 + 30) % 360
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val distanceRatio = (item.distanceKm / state.radiusKm.coerceAtLeast(1)).toFloat()
                .coerceIn(0.28f, 0.94f)
            val px = centerPx.x + (maxRadarPx * distanceRatio * cos(angleRad)).toFloat()
            val py = centerPx.y + (maxRadarPx * distanceRatio * sin(angleRad)).toFloat()
            val isSelected = selectedPin?.listing?.id == item.listing.id

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (px - pinSizePx / 2f).roundToInt(),
                            (py - pinSizePx / 2f).roundToInt()
                        )
                    }
                    .size(52.dp)
                    .shadow(if (isSelected) 10.dp else 4.dp, CircleShape)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 3.dp else 2.dp,
                        color = if (isSelected) BerryMagenta else Color.White,
                        shape = CircleShape
                    )
                    .clickable { selectedPin = item }
                    .testTag("radar_pin_${item.listing.id}")
            ) {
                MellaListingImage(
                    photoKey = item.listing.photoKey,
                    contentDescription = item.listing.titleEn,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top floating back button + location banner (Attachment 2 style)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = MellaSurface,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("radar_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = InkPrimary
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MellaSurface,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MellaBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = BerryMagenta,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${strings.locationLabel} (${state.radiusKm} km · ${state.radarListings.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = state.resolvedPlaceFull?.takeIf { it.isNotBlank() }
                                ?: if (state.isUsingGps) "GPS · ${state.activeLocation.displayName(state.language)}"
                                else state.activeLocation.displayName(state.language),
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { showLocationSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BerryMagenta),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("radar_edit_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(strings.edit, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Bottom floating selected listing preview card (or nearby summary pill)
        val preview = selectedPin
        if (preview != null) {
            val l = preview.listing
            val title = if (state.language == AppLanguage.AM) l.titleAm else l.titleEn
            Surface(
                onClick = { onOpenListing(preview) },
                shape = RoundedCornerShape(22.dp),
                color = MellaSurface,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MellaBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("radar_preview_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    MellaListingImage(
                        photoKey = l.photoKey,
                        contentDescription = title,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatEtb(l.priceEtb, state.language),
                            style = MaterialTheme.typography.labelLarge,
                            color = BerryMagenta,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = EthiopianGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = " ${String.format("%.1f", l.ratingAvg)} · ${formatDistance(preview.distanceKm, state.language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(preview) }) {
                        Icon(
                            imageVector = if (preview.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (preview.isFavorite) BerryMagenta else InkSecondary
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = MellaSurface.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MellaBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(FreshEmerald)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.language == AppLanguage.AM) {
                            "${state.radarListings.size} ማስታወቂያዎች በ${state.radiusKm} ኪ.ሜ ውስጥ • ይንኩ"
                        } else {
                            "${state.radarListings.size} listings within ${state.radiusKm} km • Tap any pin"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPrimary
                    )
                }
            }
        }
    }

    if (showLocationSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var tempRadius by remember { mutableFloatStateOf(state.radiusKm.toFloat()) }
        ModalBottomSheet(
            onDismissRequest = { showLocationSheet = false },
            sheetState = sheetState,
            containerColor = MellaSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = strings.chooseNeighborhood,
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                        showLocationSheet = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("use_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = null,
                        tint = BerryMagenta,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.useGps, color = BerryMagenta)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "${strings.radiusKmLabel}: ${tempRadius.roundToInt()} km",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary
                )
                Slider(
                    value = tempRadius,
                    onValueChange = { tempRadius = it },
                    onValueChangeFinished = { onSetRadiusKm(tempRadius.roundToInt()) },
                    valueRange = 2f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = BerryMagenta,
                        activeTrackColor = BerryMagenta
                    )
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ETHIOPIAN_LOCATIONS, key = { it.id }) { loc ->
                        val active = loc.id == state.activeLocation.id && !state.isUsingGps
                        Surface(
                            onClick = {
                                onSelectLocation(loc)
                                panOffset = Offset.Zero
                                showLocationSheet = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) BerryMagentaBlush else MellaSurfaceSubtle,
                            border = BorderStroke(1.dp, if (active) BerryMagenta else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("location_item_${loc.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = if (active) BerryMagenta else VibrantViolet,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = loc.displayName(state.language),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
