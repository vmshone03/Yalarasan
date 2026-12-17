package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val YalarasanDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimaryDark,
    onPrimary = OnCrimsonPrimaryDark,
    primaryContainer = CrimsonContainerDark,
    onPrimaryContainer = OnCrimsonContainerDark,
    secondary = TempleGoldSecondaryDark,
    onSecondary = OnTempleGoldSecondaryDark,
    secondaryContainer = TempleGoldContainerDark,
    onSecondaryContainer = OnTempleGoldContainerDark,
    tertiary = JaffnaTealTertiaryDark,
    onTertiary = OnJaffnaTealTertiaryDark,
    tertiaryContainer = JaffnaTealContainerDark,
    onTertiaryContainer = OnJaffnaTealContainerDark,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

private val YalarasanLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = OnCrimsonPrimary,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = TempleGoldSecondary,
    onSecondary = OnTempleGoldSecondary,
    secondaryContainer = TempleGoldContainer,
    onSecondaryContainer = OnTempleGoldContainer,
    tertiary = JaffnaTealTertiary,
    onTertiary = OnJaffnaTealTertiary,
    tertiaryContainer = JaffnaTealContainer,
    onTertiaryContainer = OnJaffnaTealContainer,
    background = NewsprintBackground,
    onBackground = NewsprintOnBackground,
    surface = NewsprintSurface,
    onSurface = NewsprintOnSurface,
    surfaceVariant = NewsprintSurfaceVariant,
    onSurfaceVariant = NewsprintOnSurfaceVariant,
    outline = NewsprintOutline,
    outlineVariant = NewsprintOutlineVariant,
    surfaceContainerLowest = NewsprintSurfaceContainerLowest,
    surfaceContainerLow = NewsprintSurfaceContainerLow,
    surfaceContainer = NewsprintSurfaceContainer,
    surfaceContainerHigh = NewsprintSurfaceContainerHigh,
    surfaceContainerHighest = NewsprintSurfaceContainerHighest,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

val YalarasanShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YalarasanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> YalarasanDarkColorScheme
        else -> YalarasanLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = YalarasanTypography,
        shapes = YalarasanShapes,
        content = content
    )
}
