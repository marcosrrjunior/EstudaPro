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
data class FunctionalPalette(
    val content: Color,
    val contentContainer: Color,
    val study: Color,
    val studyContainer: Color,
    val practice: Color,
    val practiceContainer: Color,
    val settings: Color,
    val planning: Color,
    val planningContainer: Color,
    val analysis: Color,
    val analysisContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val rule: Color,
    val ratingAgainBg: Color,
    val ratingAgainText: Color,
    val ratingHardBg: Color,
    val ratingHardText: Color,
    val ratingGoodBg: Color,
    val ratingGoodText: Color,
    val ratingEasyBg: Color,
    val ratingEasyText: Color,
    val noticeBg: Color,
    val noticeInk: Color,
    val alertBg: Color,
    val alertInk: Color,
    val warnBg: Color,
    val warnInk: Color,
    val isDark: Boolean
)

private val LightFunctionalPalette = FunctionalPalette(
    content = FnContentLight,
    contentContainer = FnContentLight.copy(alpha = 0.11f),
    study = FnStudyLight,
    studyContainer = FnStudyLight.copy(alpha = 0.11f),
    practice = FnPracticeLight,
    practiceContainer = FnPracticeLight.copy(alpha = 0.11f),
    settings = FnSettingsLight,
    planning = FnPlanningLight,
    planningContainer = FnPlanningLight.copy(alpha = 0.11f),
    analysis = FnAnalysisLight,
    analysisContainer = FnAnalysisLight.copy(alpha = 0.11f),
    danger = FnDangerLight,
    dangerContainer = FnDangerLight.copy(alpha = 0.11f),
    rule = PaperRule,
    ratingAgainBg = RatingAgainBgLight,
    ratingAgainText = RatingAgainTextLight,
    ratingHardBg = RatingHardBgLight,
    ratingHardText = RatingHardTextLight,
    ratingGoodBg = RatingGoodBgLight,
    ratingGoodText = RatingGoodTextLight,
    ratingEasyBg = RatingEasyBgLight,
    ratingEasyText = RatingEasyTextLight,
    noticeBg = NoticeBgLight,
    noticeInk = NoticeInkLight,
    alertBg = AlertBgLight,
    alertInk = AlertInkLight,
    warnBg = WarnBgLight,
    warnInk = WarnInkLight,
    isDark = false
)

private val DarkFunctionalPalette = FunctionalPalette(
    content = FnContentDark,
    contentContainer = FnContentDark.copy(alpha = 0.16f),
    study = FnStudyDark,
    studyContainer = FnStudyDark.copy(alpha = 0.16f),
    practice = FnPracticeDark,
    practiceContainer = FnPracticeDark.copy(alpha = 0.16f),
    settings = FnSettingsDark,
    planning = FnPlanningDark,
    planningContainer = FnPlanningDark.copy(alpha = 0.16f),
    analysis = FnAnalysisDark,
    analysisContainer = FnAnalysisDark.copy(alpha = 0.16f),
    danger = FnDangerDark,
    dangerContainer = FnDangerDark.copy(alpha = 0.16f),
    rule = DarkRule,
    ratingAgainBg = RatingAgainBgDark,
    ratingAgainText = RatingAgainTextDark,
    ratingHardBg = RatingHardBgDark,
    ratingHardText = RatingHardTextDark,
    ratingGoodBg = RatingGoodBgDark,
    ratingGoodText = RatingGoodTextDark,
    ratingEasyBg = RatingEasyBgDark,
    ratingEasyText = RatingEasyTextDark,
    noticeBg = NoticeBgDark,
    noticeInk = NoticeInkDark,
    alertBg = AlertBgDark,
    alertInk = AlertInkDark,
    warnBg = WarnBgDark,
    warnInk = WarnInkDark,
    isDark = true
)

val LocalFunctionalPalette = staticCompositionLocalOf { LightFunctionalPalette }

private val LightColorScheme = lightColorScheme(
    primary = FnContentLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9EEFA),
    onPrimaryContainer = PaperNavy,
    secondary = FnStudyLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2F2F0),
    onSecondaryContainer = Color(0xFF04443D),
    tertiary = FnPracticeLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0E9F8),
    onTertiaryContainer = Color(0xFF432170),
    background = PaperCanvas,
    onBackground = PaperInk,
    surface = PaperSheet,
    onSurface = PaperInk,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = PaperSoft,
    outline = Color(0xFF818693),
    outlineVariant = PaperRule,
    error = FnDangerLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFE8E6),
    onErrorContainer = Color(0xFF8C1D28)
)

private val DarkColorScheme = darkColorScheme(
    primary = FnContentDark,
    onPrimary = Color(0xFF14171E),
    primaryContainer = Color(0xFF233254),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = FnStudyDark,
    onSecondary = Color(0xFF14171E),
    secondaryContainer = Color(0xFF123B35),
    onSecondaryContainer = Color(0xFFCFF7EC),
    tertiary = FnPracticeDark,
    onTertiary = Color(0xFF14171E),
    tertiaryContainer = Color(0xFF34284B),
    onTertiaryContainer = Color(0xFFEADFFF),
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSheet,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkSoft,
    outline = Color(0xFF858A96),
    outlineVariant = DarkRule,
    error = FnDangerDark,
    onError = Color(0xFF14171E),
    errorContainer = Color(0xFF46272D),
    onErrorContainer = Color(0xFFFFBABC)
)

val EstudaProShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun EstudaProTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val functionalPalette = if (darkTheme) DarkFunctionalPalette else LightFunctionalPalette
    CompositionLocalProvider(LocalFunctionalPalette provides functionalPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EstudaProTypography,
            shapes = EstudaProShapes,
            content = content
        )
    }
}

object EstudaProThemeDefaults {
    val colors: FunctionalPalette
        @Composable
        get() = LocalFunctionalPalette.current
}
