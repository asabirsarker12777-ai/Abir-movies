package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme

private val AbirColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = ObsidianBlack,
    primaryContainer = CharcoalSurfaceVariant,
    onPrimaryContainer = PureWhite,
    secondary = CinemaCrimson,
    onSecondary = PureWhite,
    secondaryContainer = CinemaCrimsonDark,
    onSecondaryContainer = PureWhite,
    tertiary = RatingGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = CharcoalElevated,
    onSurface = PureWhite,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = MutedGrey,
    outline = HairlineBorder,
    outlineVariant = CharcoalSurfaceVariant,
    error = ErrorCoral,
    onError = ObsidianBlack
)

private val AbirTvColorScheme = tvDarkColorScheme(
    primary = PureWhite,
    onPrimary = ObsidianBlack,
    primaryContainer = CharcoalSurfaceVariant,
    onPrimaryContainer = PureWhite,
    secondary = CinemaCrimson,
    onSecondary = PureWhite,
    secondaryContainer = CinemaCrimsonDark,
    onSecondaryContainer = PureWhite,
    tertiary = RatingGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = CharcoalElevated,
    onSurface = PureWhite,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = MutedGrey,
    border = HairlineBorder,
    borderVariant = CharcoalSurfaceVariant,
    error = ErrorCoral,
    onError = ObsidianBlack
)

val AbirShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AbirMoviesTheme(
    isTv: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = AbirColorScheme,
        typography = Typography,
        shapes = AbirShapes
    ) {
        if (isTv) {
            TvMaterialTheme(
                colorScheme = AbirTvColorScheme,
                content = content
            )
        } else {
            content()
        }
    }
}
