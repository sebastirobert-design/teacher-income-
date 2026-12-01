package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TaxProLightColorScheme = lightColorScheme(
    primary = TreasuryEmeraldPrimary,
    onPrimary = TreasuryEmeraldOnPrimary,
    primaryContainer = TreasuryEmeraldContainer,
    onPrimaryContainer = TreasuryEmeraldOnContainer,
    secondary = TreasurySlateSecondary,
    onSecondary = TreasurySlateOnSecondary,
    secondaryContainer = TreasurySlateContainer,
    onSecondaryContainer = TreasurySlateOnContainer,
    tertiary = SovereignGoldTertiary,
    onTertiary = SovereignGoldOnTertiary,
    tertiaryContainer = SovereignGoldContainer,
    onTertiaryContainer = SovereignGoldOnContainer,
    background = LedgerPaperBg,
    onBackground = LedgerInk,
    surface = LedgerPaperSurface,
    onSurface = LedgerInk,
    surfaceVariant = LedgerPaperSurfaceVariant,
    onSurfaceVariant = LedgerMutedInk,
    surfaceContainerLowest = LedgerPaperSurface,
    surfaceContainerLow = LedgerContainerLow,
    surfaceContainer = LedgerContainer,
    surfaceContainerHigh = LedgerContainerHigh,
    outline = LedgerOutline,
    outlineVariant = LedgerOutlineVariant
)

private val TaxProDarkColorScheme = darkColorScheme(
    primary = TreasuryEmeraldPrimaryDark,
    onPrimary = TreasuryEmeraldOnPrimaryDark,
    primaryContainer = TreasuryEmeraldContainerDark,
    onPrimaryContainer = TreasuryEmeraldOnContainerDark,
    secondary = TreasurySlateSecondaryDark,
    onSecondary = TreasurySlateOnSecondaryDark,
    secondaryContainer = TreasurySlateContainerDark,
    onSecondaryContainer = TreasurySlateOnContainerDark,
    tertiary = SovereignGoldTertiaryDark,
    onTertiary = SovereignGoldOnTertiaryDark,
    tertiaryContainer = SovereignGoldContainerDark,
    onTertiaryContainer = SovereignGoldOnContainerDark,
    background = LedgerDarkBg,
    onBackground = LedgerDarkInk,
    surface = LedgerDarkSurface,
    onSurface = LedgerDarkInk,
    surfaceVariant = LedgerDarkSurfaceVariant,
    onSurfaceVariant = LedgerDarkMutedInk,
    surfaceContainerLowest = LedgerDarkBg,
    surfaceContainerLow = LedgerDarkContainerLow,
    surfaceContainer = LedgerDarkContainer,
    surfaceContainerHigh = LedgerDarkContainerHigh,
    outline = LedgerDarkOutline,
    outlineVariant = LedgerDarkOutlineVariant
)

private val TaxProShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TnTaxProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TaxProDarkColorScheme else TaxProLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FolioTypography,
        shapes = TaxProShapes,
        content = content
    )
}
