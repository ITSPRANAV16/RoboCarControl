package com.mythical.robocarcontrol.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.mythical.robocarcontrol.domain.model.ThemeMode

private val RoboDarkColorScheme = darkColorScheme(
    primary = RoboCyanPrimaryDark,
    onPrimary = RoboOnPrimaryDark,
    primaryContainer = RoboPrimaryContainerDark,
    onPrimaryContainer = RoboOnPrimaryContainerDark,
    secondary = RoboSlateSecondaryDark,
    onSecondary = RoboOnSecondaryDark,
    secondaryContainer = RoboSecondaryContainerDark,
    onSecondaryContainer = RoboOnSecondaryContainerDark,
    tertiary = RoboAmberTertiaryDark,
    onTertiary = RoboOnTertiaryDark,
    tertiaryContainer = RoboTertiaryContainerDark,
    onTertiaryContainer = RoboOnTertiaryContainerDark,
    error = RoboErrorDark,
    onError = RoboOnErrorDark,
    errorContainer = RoboErrorContainerDark,
    onErrorContainer = RoboOnErrorContainerDark,
    background = RoboBackgroundDark,
    onBackground = RoboOnBackgroundDark,
    surface = RoboSurfaceDark,
    onSurface = RoboOnSurfaceDark,
    surfaceVariant = RoboSurfaceVariantDark,
    onSurfaceVariant = RoboOnSurfaceVariantDark,
    outline = RoboOutlineDark,
    outlineVariant = RoboOutlineVariantDark,
    surfaceContainerLowest = RoboSurfaceContainerLowestDark,
    surfaceContainerLow = RoboSurfaceContainerLowDark,
    surfaceContainer = RoboSurfaceContainerDark,
    surfaceContainerHigh = RoboSurfaceContainerHighDark,
    surfaceContainerHighest = RoboSurfaceContainerHighestDark
)

private val RoboLightColorScheme = lightColorScheme(
    primary = RoboCyanPrimaryLight,
    onPrimary = RoboOnPrimaryLight,
    primaryContainer = RoboPrimaryContainerLight,
    onPrimaryContainer = RoboOnPrimaryContainerLight,
    secondary = RoboSlateSecondaryLight,
    onSecondary = RoboOnSecondaryLight,
    secondaryContainer = RoboSecondaryContainerLight,
    onSecondaryContainer = RoboOnSecondaryContainerLight,
    tertiary = RoboAmberTertiaryLight,
    onTertiary = RoboOnTertiaryLight,
    tertiaryContainer = RoboTertiaryContainerLight,
    onTertiaryContainer = RoboOnTertiaryContainerLight,
    error = RoboErrorLight,
    onError = RoboOnErrorLight,
    errorContainer = RoboErrorContainerLight,
    onErrorContainer = RoboOnErrorContainerLight,
    background = RoboBackgroundLight,
    onBackground = RoboOnBackgroundLight,
    surface = RoboSurfaceLight,
    onSurface = RoboOnSurfaceLight,
    surfaceVariant = RoboSurfaceVariantLight,
    onSurfaceVariant = RoboOnSurfaceVariantLight,
    outline = RoboOutlineLight,
    outlineVariant = RoboOutlineVariantLight,
    surfaceContainerLowest = RoboSurfaceContainerLowestLight,
    surfaceContainerLow = RoboSurfaceContainerLowLight,
    surfaceContainer = RoboSurfaceContainerLight,
    surfaceContainerHigh = RoboSurfaceContainerHighLight,
    surfaceContainerHighest = RoboSurfaceContainerHighestLight
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoboCarControlTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> RoboDarkColorScheme
        else -> RoboLightColorScheme
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
        content = content
    )
}
