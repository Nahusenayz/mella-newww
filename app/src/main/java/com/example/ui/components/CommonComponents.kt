package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ListingCategory
import com.example.data.model.ListingWithDistance
import com.example.data.model.formatDistance
import com.example.data.model.formatEtb
import com.example.i18n.MellaCopy
import com.example.ui.theme.BerryMagenta
import com.example.ui.theme.BerryMagentaBlush
import com.example.ui.theme.DarkTeal
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.EthiopianGold
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MellaBorder
import com.example.ui.theme.MellaSurface
import com.example.ui.theme.MellaSurfaceSubtle
import com.example.ui.theme.VibrantViolet
import com.example.ui.theme.VibrantVioletSoft

enum class MellaTab(val route: String) {
    HOME("home"),
    MESSAGES("messages"),
    MAP("map"),
    SAVED("saved"),
    STORE("store")
}

fun resolvePhotoModel(photoKey: String): Any = when (photoKey) {
    "coffee" -> R.drawable.img_listing_coffee
    "apartment" -> R.drawable.img_listing_apartment
    "vehicle" -> R.drawable.img_listing_vehicle
    "habesha" -> R.drawable.img_listing_habesha
    else -> photoKey
}

@Composable
fun MellaListingImage(
    photoKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val fallbackRes = when (photoKey) {
        "coffee" -> R.drawable.img_listing_coffee
        "apartment" -> R.drawable.img_listing_apartment
        "vehicle" -> R.drawable.img_listing_vehicle
        else -> R.drawable.img_listing_habesha
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
    AsyncImage(
        model = resolvePhotoModel(photoKey),
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier.background(MellaSurfaceSubtle)
    )
}

fun categoryIcon(category: ListingCategory): ImageVector = when (category) {
    ListingCategory.ALL -> Icons.Filled.Apps
    ListingCategory.PRODUCTS -> Icons.Filled.ShoppingBag
    ListingCategory.SERVICES -> Icons.Filled.HomeRepairService
    ListingCategory.PROPERTIES -> Icons.Filled.Apartment
    ListingCategory.VEHICLES -> Icons.Filled.DirectionsCar
    ListingCategory.BUSINESSES -> Icons.Filled.Storefront
    ListingCategory.JOBS -> Icons.Filled.Work
}

fun categoryTint(category: ListingCategory): Color = when (category) {
    ListingCategory.ALL -> BerryMagenta
    ListingCategory.PRODUCTS -> BerryMagenta
    ListingCategory.SERVICES -> VibrantViolet
    ListingCategory.PROPERTIES -> DarkTeal
    ListingCategory.VEHICLES -> DeepIndigo
    ListingCategory.BUSINESSES -> FreshEmerald
    ListingCategory.JOBS -> Color(0xFFD97706)
}

@Composable
fun CategoryRingStrip(
    selectedCategory: ListingCategory,
    language: AppLanguage,
    onSelect: (ListingCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(ListingCategory.entries, key = { it.key }) { cat ->
            val selected = cat == selectedCategory
            val tint = categoryTint(cat)
            val borderColor by animateColorAsState(
                targetValue = if (selected) BerryMagenta else Color.Transparent,
                label = "cat_border"
            )
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.05f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "cat_scale"
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(cat) }
                    .padding(vertical = 4.dp)
                    .testTag("category_${cat.key}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(58.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .border(width = 2.dp, color = borderColor, shape = CircleShape)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(if (selected) BerryMagentaBlush else MellaSurfaceSubtle)
                ) {
                    Icon(
                        imageVector = categoryIcon(cat),
                        contentDescription = if (language == AppLanguage.AM) cat.labelAm else cat.labelEn,
                        tint = if (selected) BerryMagenta else tint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (language == AppLanguage.AM) cat.labelAm else cat.labelEn,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) BerryMagenta else InkSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun DiscoveryListingCard(
    item: ListingWithDistance,
    language: AppLanguage,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listing = item.listing
    val title = if (language == AppLanguage.AM) listing.titleAm else listing.titleEn
    val unit = if (language == AppLanguage.AM) listing.priceUnitAm else listing.priceUnitEn
    val heartScale by animateFloatAsState(
        targetValue = if (item.isFavorite) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "fav_scale"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MellaSurface,
        border = BorderStroke(1.dp, MellaBorder),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("listing_card_${listing.id}")
    ) {
        Column {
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
                if (listing.isPromoted) {
                    Surface(
                        color = BerryMagenta,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.AM) "ተለይቶ የቀረበ" else "Featured",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("fav_btn_${listing.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.9f))
                    ) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (item.isFavorite) BerryMagenta else InkSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .scale(heartScale)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = EthiopianGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = String.format("%.1f", listing.ratingAvg),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildString {
                            append(formatEtb(listing.priceEtb, language))
                            if (unit.isNotBlank()) append(" $unit")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = BerryMagenta,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${if (language == AppLanguage.AM) listing.subCityAm else listing.subCityEn} · ${formatDistance(item.distanceKm, language)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Seller Suite 2-column scrim photo grid card inspired directly by Attachment 1 ("My Products").
 */
@Composable
fun SellerGridCard(
    item: ListingWithDistance,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listing = item.listing
    val title = if (language == AppLanguage.AM) listing.titleAm else listing.titleEn
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MellaSurfaceSubtle,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.86f)
            .testTag("seller_card_${listing.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MellaListingImage(
                photoKey = listing.photoKey,
                contentDescription = title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color(0xCC14121E)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatEtb(listing.priceEtb, language),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = EthiopianGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = String.format("%.1f", listing.ratingAvg),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VerifiedBadge(label: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xFFE5F6F0),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = label,
                tint = FreshEmerald,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = DarkTeal,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(BerryMagentaBlush)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BerryMagenta,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun MellaBottomBar(
    currentTab: MellaTab,
    unreadMessages: Int,
    strings: MellaCopy,
    onSelect: (MellaTab) -> Unit
) {
    val activeAccent = if (currentTab == MellaTab.STORE) VibrantViolet else BerryMagenta
    val items = listOf(
        Triple(MellaTab.HOME, strings.navHome, Pair(Icons.Filled.Home, Icons.Outlined.Home)),
        Triple(MellaTab.MESSAGES, strings.navMessages, Pair(Icons.Filled.Mail, Icons.Outlined.MailOutline)),
        Triple(MellaTab.MAP, strings.navMap, Pair(Icons.Filled.Search, Icons.Outlined.Search)),
        Triple(MellaTab.SAVED, strings.navSaved, Pair(Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder)),
        Triple(MellaTab.STORE, strings.navStore, Pair(Icons.Filled.Person, Icons.Outlined.PersonOutline))
    )
    Surface(
        color = MellaSurface,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MellaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = 6.dp, horizontal = 8.dp)
        ) {
            items.forEach { (tab, label, icons) ->
                val selected = tab == currentTab
                val tint by animateColorAsState(
                    targetValue = if (selected) activeAccent else InkMuted,
                    label = "nav_tint"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 4.dp)
                        .testTag("nav_${tab.route}")
                ) {
                    Box {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) activeAccent.copy(alpha = 0.12f)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (tab == MellaTab.MESSAGES && unreadMessages > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 2.dp, end = 10.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BerryMagenta)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = tint,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun MellaNavigationRail(
    currentTab: MellaTab,
    strings: MellaCopy,
    onSelect: (MellaTab) -> Unit
) {
    val activeAccent = if (currentTab == MellaTab.STORE) VibrantViolet else BerryMagenta
    val items = listOf(
        Triple(MellaTab.HOME, strings.navHome, Pair(Icons.Filled.Home, Icons.Outlined.Home)),
        Triple(MellaTab.MESSAGES, strings.navMessages, Pair(Icons.Filled.Mail, Icons.Outlined.MailOutline)),
        Triple(MellaTab.MAP, strings.navMap, Pair(Icons.Filled.Search, Icons.Outlined.Search)),
        Triple(MellaTab.SAVED, strings.navSaved, Pair(Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder)),
        Triple(MellaTab.STORE, strings.navStore, Pair(Icons.Filled.Person, Icons.Outlined.PersonOutline))
    )
    NavigationRail(containerColor = MellaSurface) {
        Spacer(Modifier.height(16.dp))
        items.forEach { (tab, label, icons) ->
            val selected = tab == currentTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label
                    )
                },
                label = { Text(label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = activeAccent,
                    selectedTextColor = activeAccent,
                    indicatorColor = if (tab == MellaTab.STORE) VibrantVioletSoft else BerryMagentaBlush,
                    unselectedIconColor = InkMuted,
                    unselectedTextColor = InkMuted
                ),
                modifier = Modifier.testTag("rail_${tab.route}")
            )
        }
    }
}
