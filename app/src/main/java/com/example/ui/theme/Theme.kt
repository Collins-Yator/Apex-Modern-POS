package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = PosPrimaryDark,
    onPrimary = PosOnPrimaryDark,
    primaryContainer = PosPrimaryContainerDark,
    onPrimaryContainer = PosOnPrimaryContainerDark,
    secondary = PosSecondaryDark,
    onSecondary = PosOnSecondaryDark,
    secondaryContainer = PosSecondaryContainerDark,
    onSecondaryContainer = PosOnSecondaryContainerDark,
    tertiary = PosTertiaryDark,
    onTertiary = PosOnTertiaryDark,
    tertiaryContainer = PosTertiaryContainerDark,
    onTertiaryContainer = PosOnTertiaryContainerDark,
    background = PosBackgroundDark,
    onBackground = PosOnBackgroundDark,
    surface = PosSurfaceDark,
    onSurface = PosOnSurfaceDark,
    surfaceVariant = PosSurfaceVariantDark,
    onSurfaceVariant = PosOnSurfaceVariantDark,
    outline = PosOutlineDark,
    outlineVariant = PosOutlineVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = PosPrimaryLight,
    onPrimary = PosOnPrimaryLight,
    primaryContainer = PosPrimaryContainerLight,
    onPrimaryContainer = PosOnPrimaryContainerLight,
    secondary = PosSecondaryLight,
    onSecondary = PosOnSecondaryLight,
    secondaryContainer = PosSecondaryContainerLight,
    onSecondaryContainer = PosOnSecondaryContainerLight,
    tertiary = PosTertiaryLight,
    onTertiary = PosOnTertiaryLight,
    tertiaryContainer = PosTertiaryContainerLight,
    onTertiaryContainer = PosOnTertiaryContainerLight,
    background = PosBackgroundLight,
    onBackground = PosOnBackgroundLight,
    surface = PosSurfaceLight,
    onSurface = PosOnSurfaceLight,
    surfaceVariant = PosSurfaceVariantLight,
    onSurfaceVariant = PosOnSurfaceVariantLight,
    outline = PosOutlineLight,
    outlineVariant = PosOutlineVariantLight
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep POS brand consistency
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

