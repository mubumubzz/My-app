package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KifafLightColorScheme = lightColorScheme(
    primary = NavyObsidian,
    onPrimary = GoldLight,
    primaryContainer = IvoryPaper,
    onPrimaryContainer = NavyObsidian,
    secondary = BurnishedGold,
    onSecondary = PureWhite,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = GoldDark,
    tertiary = AtelierBlue,
    onTertiary = PureWhite,
    tertiaryContainer = AtelierBlueSoft,
    onTertiaryContainer = AtelierBlue,
    background = AlabasterBg,
    onBackground = NavyObsidian,
    surface = PureWhite,
    onSurface = NavyObsidian,
    surfaceVariant = IvoryPaper,
    onSurfaceVariant = MutedSlate,
    outline = SlateBorder,
    outlineVariant = SandBorder,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonSoft,
    onErrorContainer = CrimsonError
)

private val KifafDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = NavyObsidian,
    primaryContainer = NavySlate,
    onPrimaryContainer = GoldLight,
    secondary = GoldLight,
    onSecondary = NavyObsidian,
    secondaryContainer = GoldDark,
    onSecondaryContainer = PureWhite,
    tertiary = AtelierBlueSoft,
    onTertiary = AtelierBlue,
    background = NavyObsidian,
    onBackground = IvoryPaper,
    surface = NavySlate,
    onSurface = IvoryPaper,
    surfaceVariant = NavyObsidian,
    onSurfaceVariant = GoldLight,
    outline = MutedSlate,
    outlineVariant = NavySlate,
    error = CrimsonError,
    onError = PureWhite
)

val KifafShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun KifafCoutureTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KifafDarkColorScheme else KifafLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KifafTypography,
        shapes = KifafShapes,
        content = content
    )
}
