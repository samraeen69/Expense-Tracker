package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class KarobarExtendedColors(
    val headerMaroon: Color,
    val banknoteCard: Color,
    val actionTile: Color,
    val floatingNav: Color,
    val incomeGreen: Color,
    val incomeGreenSoft: Color,
    val expenseRed: Color,
    val expenseRedSoft: Color,
    val brassGold: Color,
    val brassGoldSoft: Color,
    val parchmentSky: Color,
    val parchmentSheet: Color,
)

private val LightExtendedColors = KarobarExtendedColors(
    headerMaroon = BanknoteDeepMaroon,
    banknoteCard = BanknoteCream,
    actionTile = BanknoteCream,
    floatingNav = PureIvory,
    incomeGreen = IncomeForest,
    incomeGreenSoft = IncomeForestSoft,
    expenseRed = ExpenseCrimson,
    expenseRedSoft = ExpenseCrimsonSoft,
    brassGold = GoldBrass,
    brassGoldSoft = GoldBrassSoft,
    parchmentSky = ParchmentSky,
    parchmentSheet = ParchmentSheet,
)

private val DarkExtendedColors = KarobarExtendedColors(
    headerMaroon = ObsidianHeader,
    banknoteCard = ObsidianCard,
    actionTile = ObsidianCard,
    floatingNav = ObsidianSurface,
    incomeGreen = DarkIncomeGreen,
    incomeGreenSoft = Color(0xFF143524),
    expenseRed = DarkCrimsonPrimary,
    expenseRedSoft = Color(0xFF421A1F),
    brassGold = Color(0xFFE8B968),
    brassGoldSoft = Color(0xFF3A2D17),
    parchmentSky = Color(0xFF211614),
    parchmentSheet = Color(0xFF2B1D1B),
)

val LocalKarobarColors = staticCompositionLocalOf { LightExtendedColors }

private val KarobarLightColorScheme = lightColorScheme(
    primary = BanknoteActionCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBDADB),
    onPrimaryContainer = BanknoteDarkCrimson,
    secondary = GoldBrass,
    onSecondary = Color.White,
    secondaryContainer = GoldBrassSoft,
    onSecondaryContainer = Color(0xFF422C06),
    tertiary = BanknoteDeepMaroon,
    onTertiary = Color.White,
    background = ParchmentBlush,
    onBackground = InkCharcoal,
    surface = BanknoteCream,
    onSurface = InkCharcoal,
    surfaceVariant = ParchmentSheet,
    onSurfaceVariant = InkMuted,
    outline = InkOutline,
    outlineVariant = Color(0xFFE5D2CC),
    error = ExpenseCrimson,
    onError = Color.White,
)

private val KarobarDarkColorScheme = darkColorScheme(
    primary = DarkCrimsonPrimary,
    onPrimary = Color(0xFF2B0609),
    primaryContainer = ObsidianHeader,
    onPrimaryContainer = Color(0xFFFFDAD9),
    secondary = Color(0xFFE5B562),
    onSecondary = Color(0xFF291B03),
    secondaryContainer = Color(0xFF3D2E15),
    onSecondaryContainer = Color(0xFFFFE4B5),
    tertiary = BanknoteCrimson,
    onTertiary = Color.White,
    background = ObsidianBackground,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = ObsidianOnSurfaceMuted,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF382528),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

val KarobarShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun KarobarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KarobarDarkColorScheme else KarobarLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalKarobarColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KarobarTypography,
            shapes = KarobarShapes,
            content = content,
        )
    }
}
