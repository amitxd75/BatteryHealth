package `in`.xd.batteryHealth

import android.app.Activity
import android.os.Build
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// ── Spacing Tokens (M3 Expressive 8dp rhythm) ────────────────────────────────
object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val bottomBarClearance = 104.dp
}

// ── Variable Google Sans Flex Type System ────────────────────────────────────
@OptIn(ExperimentalTextApi::class)
private fun flexFont(weight: FontWeight, roundness: Float, opticalSize: Float, width: Float = 100f) = Font(
    resId = R.font.google_sans_flex,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.width(width),
        FontVariation.opticalSizing(opticalSize.sp),
        FontVariation.Setting("ROND", roundness)
    )
)

val GoogleSansDisplay = FontFamily(
    flexFont(FontWeight.Medium, roundness = 100f, opticalSize = 72f, width = 96f),
    flexFont(FontWeight.SemiBold, roundness = 100f, opticalSize = 72f, width = 96f),
    flexFont(FontWeight.Bold, roundness = 100f, opticalSize = 72f, width = 95f)
)

val GoogleSansHeadline = FontFamily(
    flexFont(FontWeight.Medium, roundness = 65f, opticalSize = 32f, width = 99f),
    flexFont(FontWeight.SemiBold, roundness = 65f, opticalSize = 32f, width = 98f),
    flexFont(FontWeight.Bold, roundness = 65f, opticalSize = 32f, width = 98f)
)

val GoogleSans = FontFamily(
    flexFont(FontWeight.Normal, roundness = 22f, opticalSize = 16f, width = 100f),
    flexFont(FontWeight.Medium, roundness = 28f, opticalSize = 16f, width = 100f),
    flexFont(FontWeight.SemiBold, roundness = 35f, opticalSize = 18f, width = 100f),
    flexFont(FontWeight.Bold, roundness = 40f, opticalSize = 18f, width = 100f)
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

// ── M3 Expressive Color Schemes (Rich Emerald-Pine + Dynamic Wallpaper) ──────
private val ExpressiveLight = lightColorScheme(
    primary = Color(0xFF006B58),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9AF2DA),
    onPrimaryContainer = Color(0xFF002019),
    secondary = Color(0xFF43645A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC8EAE0),
    onSecondaryContainer = Color(0xFF052019),
    tertiary = Color(0xFF285EA7),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6E3FF),
    onTertiaryContainer = Color(0xFF001B3E),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3F8F5),
    onBackground = Color(0xFF131D1A),
    surface = Color(0xFFF3F8F5),
    onSurface = Color(0xFF131D1A),
    surfaceVariant = Color(0xFFDAE5DF),
    onSurfaceVariant = Color(0xFF3E4945),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECF3EF),
    surfaceContainer = Color(0xFFE5EEE9),
    surfaceContainerHigh = Color(0xFFDEE8E2),
    surfaceContainerHighest = Color(0xFFD7E2DC),
    outline = Color(0xFF6E7974),
    outlineVariant = Color(0xFFBECAC3),
    inverseSurface = Color(0xFF25322E),
    inverseOnSurface = Color(0xFFE8F2ED),
    inversePrimary = Color(0xFF77DABF)
)

private val ExpressiveDark = darkColorScheme(
    primary = Color(0xFF77DABF),
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF005142),
    onPrimaryContainer = Color(0xFF9BF5DC),
    secondary = Color(0xFFAECDC3),
    onSecondary = Color(0xFF16352D),
    secondaryContainer = Color(0xFF2C4C43),
    onSecondaryContainer = Color(0xFFCAECE1),
    tertiary = Color(0xFFA8C8FF),
    onTertiary = Color(0xFF003063),
    tertiaryContainer = Color(0xFF0D468A),
    onTertiaryContainer = Color(0xFFD6E3FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0C1411),
    onBackground = Color(0xFFDEE7E2),
    surface = Color(0xFF0C1411),
    onSurface = Color(0xFFDEE7E2),
    surfaceVariant = Color(0xFF3B4943),
    onSurfaceVariant = Color(0xFFBDCAC3),
    surfaceContainerLowest = Color(0xFF070E0C),
    surfaceContainerLow = Color(0xFF131D19),
    surfaceContainer = Color(0xFF18221E),
    surfaceContainerHigh = Color(0xFF212C28),
    surfaceContainerHighest = Color(0xFF2B3732),
    outline = Color(0xFF87948D),
    outlineVariant = Color(0xFF3C4A44),
    inverseSurface = Color(0xFFDEE7E2),
    inverseOnSurface = Color(0xFF25322E),
    inversePrimary = Color(0xFF006B58)
)

private val ExpressiveAmoled = ExpressiveDark.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0C100F),
    surfaceContainer = Color(0xFF131816),
    surfaceContainerHigh = Color(0xFF1A211E),
    surfaceContainerHighest = Color(0xFF232B28),
    outlineVariant = Color(0xFF2F3B36)
)

// ── Semantic Battery Status Colors (harmonized to light/dark/dynamic) ────────
@Immutable
data class BatterySemanticColors(
    val healthy: Color,
    val healthyContainer: Color,
    val onHealthyContainer: Color,
    val charging: Color,
    val chargingGlow: Color,
    val discharging: Color,
    val caution: Color,
    val cautionContainer: Color,
    val onCautionContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
    val deepSleep: Color,
    val screenOn: Color,
    val screenOff: Color,
    val tempCurve: Color
)

private fun buildSemanticColors(scheme: ColorScheme, isDark: Boolean): BatterySemanticColors {
    val baseHealthy = if (isDark) Color(0xFF66E2B0) else Color(0xFF007A56)
    val baseCaution = if (isDark) Color(0xFFFFC169) else Color(0xFFB36300)
    val baseCritical = scheme.error
    val baseCharging = if (isDark) Color(0xFF5FE8C2) else Color(0xFF007D60)
    val baseDischarging = if (isDark) Color(0xFF9AC5FF) else Color(0xFF245BA6)
    val baseTemp = if (isDark) Color(0xFFFFAD7A) else Color(0xFFC2531B)
    val baseDeep = if (isDark) Color(0xFF9FA8FF) else Color(0xFF4954B0)

    return BatterySemanticColors(
        healthy = lerp(baseHealthy, scheme.primary, 0.25f),
        healthyContainer = if (isDark) Color(0xFF0F3D2E) else Color(0xFFCBF5E4),
        onHealthyContainer = if (isDark) Color(0xFFA7F7D5) else Color(0xFF002116),
        charging = lerp(baseCharging, scheme.primary, 0.3f),
        chargingGlow = lerp(baseCharging, scheme.primaryContainer, 0.25f),
        discharging = lerp(baseDischarging, scheme.tertiary, 0.35f),
        caution = baseCaution,
        cautionContainer = if (isDark) Color(0xFF4A2E00) else Color(0xFFFFE5B8),
        onCautionContainer = if (isDark) Color(0xFFFFDCA3) else Color(0xFF2E1A00),
        critical = baseCritical,
        criticalContainer = scheme.errorContainer,
        onCriticalContainer = scheme.onErrorContainer,
        deepSleep = baseDeep,
        screenOn = scheme.primary,
        screenOff = if (isDark) Color(0xFF83968F) else Color(0xFF5C7269),
        tempCurve = baseTemp
    )
}

val LocalBatteryColors = staticCompositionLocalOf {
    buildSemanticColors(ExpressiveDark, isDark = true)
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimatedVisibilityScope = staticCompositionLocalOf<androidx.compose.animation.AnimatedVisibilityScope?> { null }

val batteryColors: BatterySemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalBatteryColors.current

// ── M3 Expressive Typography & Shapes ────────────────────────────────────────
private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold, fontSize = 57.sp, lineHeight = 60.sp, letterSpacing = (-2.0).sp, fontFeatureSettings = "tnum"),
    displayMedium = TextStyle(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1.4).sp, fontFeatureSettings = "tnum"),
    displaySmall = TextStyle(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.9).sp, fontFeatureSettings = "tnum"),
    headlineLarge = TextStyle(fontFamily = GoogleSansHeadline, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontFamily = GoogleSansHeadline, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = GoogleSansHeadline, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = GoogleSansHeadline, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.05.sp),
    titleSmall = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
    bodyMedium = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.15.sp),
    bodySmall = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.25.sp),
    labelLarge = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = GoogleSans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp)
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BatteryTheme(themeMode: Int, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        1 -> false
        2, 3 -> true
        else -> systemDark
    }
    val scheme: ColorScheme = when (themeMode) {
        1 -> ExpressiveLight
        2 -> ExpressiveDark
        3 -> ExpressiveAmoled
        else -> {
            try {
                if (Build.VERSION.SDK_INT >= 31) {
                    if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } else if (systemDark) ExpressiveDark else ExpressiveLight
            } catch (_: Throwable) {
                if (systemDark) ExpressiveDark else ExpressiveLight
            }
        }
    }
    val semantics = buildSemanticColors(scheme, useDark || scheme.background.luminance() < 0.35f)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !useDark
            }
        }
    }
    CompositionLocalProvider(LocalBatteryColors provides semantics) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = ExpressiveShapes,
            typography = AppTypography,
            content = content
        )
    }
}
