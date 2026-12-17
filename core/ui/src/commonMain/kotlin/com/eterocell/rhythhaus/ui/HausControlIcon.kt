package com.eterocell.rhythhaus.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Symbols whose accessibility text is supplied by the containing control. */
public enum class HausControlSymbol {
    More,
    Favorite,
    NotFavorite,
    Play,
    Up,
    Down,
    Remove,
}

/**
 * Decoration for controls and rows that already own their accessible labels.
 */
@Composable
public fun HausControlIcon(symbol: HausControlSymbol, color: Color) {
    Icon(
        imageVector =
            when (symbol) {
                HausControlSymbol.More -> Icons.Filled.MoreVert
                HausControlSymbol.Favorite -> Icons.Filled.Favorite
                HausControlSymbol.NotFavorite -> Icons.Filled.FavoriteBorder
                HausControlSymbol.Play -> Icons.Filled.PlayArrow
                HausControlSymbol.Up -> Icons.Filled.ArrowUpward
                HausControlSymbol.Down -> Icons.Filled.ArrowDownward
                HausControlSymbol.Remove -> Icons.Filled.Close
            },
        contentDescription = null,
        tint = color,
    )
}
