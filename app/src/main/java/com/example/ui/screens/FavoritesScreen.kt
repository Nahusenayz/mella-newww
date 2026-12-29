package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.ListingWithDistance
import com.example.i18n.MellaCopy
import com.example.ui.components.DiscoveryListingCard
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MellaBackground

@Composable
fun FavoritesScreen(
    favorites: List<ListingWithDistance>,
    language: AppLanguage,
    strings: MellaCopy,
    onOpenListing: (ListingWithDistance) -> Unit,
    onToggleFavorite: (ListingWithDistance) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MellaBackground)
    ) {
        Text(
            text = strings.savedTitle,
            style = MaterialTheme.typography.displaySmall,
            color = InkPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
        )
        if (favorites.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.FavoriteBorder,
                title = strings.savedEmptyTitle,
                subtitle = strings.savedEmptySubtitle,
                modifier = Modifier.weight(1f)
            )
        } else {
            val rows = favorites.chunked(2)
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(rows, key = { pair -> pair.joinToString("_") { it.listing.id } }) { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        DiscoveryListingCard(
                            item = pair[0],
                            language = language,
                            onClick = { onOpenListing(pair[0]) },
                            onToggleFavorite = { onToggleFavorite(pair[0]) },
                            modifier = Modifier.weight(1f)
                        )
                        if (pair.size > 1) {
                            DiscoveryListingCard(
                                item = pair[1],
                                language = language,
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
    }
}
