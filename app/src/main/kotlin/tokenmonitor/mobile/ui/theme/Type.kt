package tokenmonitor.mobile.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import tokenmonitor.mobile.R

private fun geist(weight: Int) = Font(
    resId = R.font.geist,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Geist (OFL, bundled) for headings and every figure; body copy stays on the system font. */
val Geist = FontFamily(geist(400), geist(500), geist(600))

private const val TABULAR = "tnum"

/**
 * One numeral style on three steps: the leading window's share, the figure that ends a row, and inline figures.
 * All use tabular digits so columns of times and percentages line up.
 */
@Immutable
data class Figures(val hero: TextStyle, val row: TextStyle, val inline: TextStyle)

internal val AppFigures = Figures(
    hero = TextStyle(
        fontFamily = Geist,
        fontWeight = FontWeight.SemiBold,
        fontSize = 84.sp,
        lineHeight = 84.sp,
        letterSpacing = (-3).sp,
        fontFeatureSettings = TABULAR,
    ),
    row = TextStyle(
        fontFamily = Geist,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = TABULAR,
    ),
    inline = TextStyle(
        fontFamily = Geist,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = TABULAR,
    ),
)

private val base = Typography()

private fun TextStyle.geist(weight: FontWeight, tracking: Float = 0f) =
    copy(fontFamily = Geist, fontWeight = weight, letterSpacing = tracking.sp, fontFeatureSettings = TABULAR)

internal val AppTypography = Typography(
    displayLarge = base.displayLarge.geist(FontWeight.Medium, -1.5f),
    displayMedium = base.displayMedium.geist(FontWeight.Medium, -1f),
    displaySmall = base.displaySmall.geist(FontWeight.Medium, -0.5f),
    headlineLarge = base.headlineLarge.geist(FontWeight.SemiBold, -0.5f),
    headlineMedium = base.headlineMedium.geist(FontWeight.SemiBold, -0.5f),
    headlineSmall = base.headlineSmall.geist(FontWeight.SemiBold, -0.25f),
    titleLarge = base.titleLarge.geist(FontWeight.SemiBold, -0.2f),
    titleMedium = base.titleMedium.geist(FontWeight.SemiBold),
    titleSmall = base.titleSmall.geist(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(letterSpacing = 0.sp),
    bodyMedium = base.bodyMedium.copy(letterSpacing = 0.sp),
    bodySmall = base.bodySmall.copy(letterSpacing = 0.sp),
    labelLarge = base.labelLarge.copy(letterSpacing = 0.sp),
    labelMedium = base.labelMedium.copy(letterSpacing = 0.sp),
    labelSmall = base.labelSmall.copy(letterSpacing = 0.sp),
)
