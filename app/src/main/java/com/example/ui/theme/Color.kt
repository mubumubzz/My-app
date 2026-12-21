package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

val NavyObsidian = Color(0xFF0F172A)
val NavySlate = Color(0xFF1E293B)
val BurnishedGold = Color(0xFFC5A059)
val GoldLight = Color(0xFFE7CFA0)
val GoldDark = Color(0xFF9A742E)
val BrandCreamBg = Color(0xFFE7D9BF)

val IvoryPaper = Color(0xFFFAF8F5)
val AlabasterBg = Color(0xFFF4F1EA)
val PureWhite = Color(0xFFFFFFFF)
val SandBorder = Color(0xFFE5DFD3)
val SlateBorder = Color(0xFFCBD5E1)
val MutedSlate = Color(0xFF64748B)

val AtelierBlue = Color(0xFF1D4ED8)
val AtelierBlueSoft = Color(0xFFEFF6FF)
val EmeraldSuccess = Color(0xFF059669)
val EmeraldSoft = Color(0xFFECFDF5)
val CrimsonError = Color(0xFFDC2626)
val CrimsonSoft = Color(0xFFFEF2F2)
val AmberHighlight = Color(0xFFD97706)
val AmberSoft = Color(0xFFFFFBEB)

@Immutable
data class KifafColors(
    val isDark: Boolean = false,
    val isGlassStyle: Boolean = false,
    val pageBg: Color = AlabasterBg,
    val cardBg: Color = PureWhite,
    val subtleBg: Color = IvoryPaper,
    val elevatedSlateBg: Color = Color(0xFFF1F5F9),
    val chipNeutralBg: Color = Color(0xFFE2E8F0),
    val textPrimary: Color = NavyObsidian,
    val textMuted: Color = MutedSlate,
    val sandBorder: Color = SandBorder,
    val slateBorder: Color = SlateBorder,
    val blue: Color = AtelierBlue,
    val blueSoft: Color = AtelierBlueSoft,
    val emerald: Color = EmeraldSuccess,
    val emeraldSoft: Color = EmeraldSoft,
    val crimson: Color = CrimsonError,
    val crimsonSoft: Color = CrimsonSoft,
    val amber: Color = AmberHighlight,
    val amberSoft: Color = AmberSoft,
    val amberOnSoft: Color = Color(0xFF92400E),
    val goldText: Color = GoldDark
)

val LightKifafColors = KifafColors()

val DarkKifafColors = KifafColors(
    isDark = true,
    isGlassStyle = false,
    pageBg = Color(0xFF0B1120),
    cardBg = Color(0xFF162032),
    subtleBg = Color(0xFF1E293B),
    elevatedSlateBg = Color(0xFF223047),
    chipNeutralBg = Color(0xFF28354B),
    textPrimary = Color(0xFFF8FAFC),
    textMuted = Color(0xFF94A3B8),
    sandBorder = Color(0xFF2D3B52),
    slateBorder = Color(0xFF3E4F6B),
    blue = Color(0xFF60A5FA),
    blueSoft = Color(0xFF132645),
    emerald = Color(0xFF34D399),
    emeraldSoft = Color(0xFF0C2B20),
    crimson = Color(0xFFF87171),
    crimsonSoft = Color(0xFF34141A),
    amber = Color(0xFFFBBF24),
    amberSoft = Color(0xFF2F230D),
    amberOnSoft = Color(0xFFFDE68A),
    goldText = GoldLight
)

val GlassLightKifafColors = KifafColors(
    isDark = false,
    isGlassStyle = true,
    pageBg = Color(0xFFBAC8DA),
    cardBg = Color(0xA6FFFFFF),
    subtleBg = Color(0x73F4F8FD),
    elevatedSlateBg = Color(0x99EBF2FA),
    chipNeutralBg = Color(0x8CDCE7F4),
    textPrimary = Color(0xFF0B1526),
    textMuted = Color(0xFF3E526B),
    sandBorder = Color(0xD9FFFFFF),
    slateBorder = Color(0xB8FFFFFF),
    blue = Color(0xFF1D4ED8),
    blueSoft = Color(0xD6DBEAFE),
    emerald = Color(0xFF047857),
    emeraldSoft = Color(0xD6D1FAE5),
    crimson = Color(0xFFDC2626),
    crimsonSoft = Color(0xD6FEE2E2),
    amber = Color(0xFFD97706),
    amberSoft = Color(0xD6FEF3C7),
    amberOnSoft = Color(0xFF92400E),
    goldText = Color(0xFF835E18)
)

val GlassDarkKifafColors = KifafColors(
    isDark = true,
    isGlassStyle = true,
    pageBg = Color(0xFF0A1222),
    cardBg = Color(0x6B1C2F4E),
    subtleBg = Color(0x57263D62),
    elevatedSlateBg = Color(0x702B446B),
    chipNeutralBg = Color(0x66314A73),
    textPrimary = Color(0xFFF8FAFC),
    textMuted = Color(0xFFC2D2E8),
    sandBorder = Color(0x70E2EEFF),
    slateBorder = Color(0x5CE2EEFF),
    blue = Color(0xFF60A5FA),
    blueSoft = Color(0xA6172554),
    emerald = Color(0xFF34D399),
    emeraldSoft = Color(0xA6064E3B),
    crimson = Color(0xFFF87171),
    crimsonSoft = Color(0xA6450A0A),
    amber = Color(0xFFFBBF24),
    amberSoft = Color(0xA63B2F13),
    amberOnSoft = Color(0xFFFDE68A),
    goldText = GoldLight
)
