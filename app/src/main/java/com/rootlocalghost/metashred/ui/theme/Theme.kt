package com.rootlocalghost.metashred.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.rootlocalghost.metashred.data.FontChoice
import com.rootlocalghost.metashred.data.ThemeMode

@Immutable
data class MetaShredSemanticColors(
    val success: Color,
    val warning: Color,
    val limeAccent: Color,
    val limeHover: Color,
    val limeText: Color,
    val limeSoft: Color,
    val onLime: Color
)

private val LightSemanticColors = MetaShredSemanticColors(
    success = Color(0xFF1E7E34),
    warning = Color(0xFFB45309),
    limeAccent = Color(0xFFB8F229),
    limeHover = Color(0xFFA3E018),
    limeText = Color(0xFF3B6300),
    limeSoft = Color(0xFFE9F9C6),
    onLime = Color(0xFF141F0D)
)

private val DarkSemanticColors = MetaShredSemanticColors(
    success = Color(0xFF5CE07B),
    warning = Color(0xFFFBBF24),
    limeAccent = Color(0xFFC3FF38),
    limeHover = Color(0xFFD2FF66),
    limeText = Color(0xFFC3FF38),
    limeSoft = Color(0xFF253614),
    onLime = Color(0xFF0D110A)
)

private val BlackSemanticColors = MetaShredSemanticColors(
    success = Color(0xFF5CE07B),
    warning = Color(0xFFFBBF24),
    limeAccent = Color(0xFFC3FF38),
    limeHover = Color(0xFFD2FF66),
    limeText = Color(0xFFC3FF38),
    limeSoft = Color(0xFF1A240E),
    onLime = Color(0xFF000000)
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val SignatureLimeLightColorScheme = lightColorScheme(
    primary = Color(0xFFB8F229),
    onPrimary = Color(0xFF141F0D),
    primaryContainer = Color(0xFFE9F9C6),
    onPrimaryContainer = Color(0xFF3B6300),
    secondary = Color(0xFF3B6300),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9F9C6),
    onSecondaryContainer = Color(0xFF141F0D),
    tertiary = Color(0xFF1E7E34),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6F5DE),
    onTertiaryContainer = Color(0xFF0D3B18),
    background = Color(0xFFF7F9F4),
    onBackground = Color(0xFF141F0D),
    surface = Color(0xFFF7F9F4),
    onSurface = Color(0xFF141F0D),
    surfaceVariant = Color(0xFFEFF4E8),
    onSurfaceVariant = Color(0xFF4A5A3E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F6EE),
    surfaceContainer = Color(0xFFEFF4E8),
    surfaceContainerHigh = Color(0xFFE6EEDE),
    surfaceContainerHighest = Color(0xFFD8E2CA),
    outline = Color(0xFF5B6B4F),
    outlineVariant = Color(0xFFD8E2CA),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDEAEA),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val SignatureLimeDarkColorScheme = darkColorScheme(
    primary = Color(0xFFC3FF38),
    onPrimary = Color(0xFF0D110A),
    primaryContainer = Color(0xFF253614),
    onPrimaryContainer = Color(0xFFC3FF38),
    secondary = Color(0xFFC3FF38),
    onSecondary = Color(0xFF0D110A),
    secondaryContainer = Color(0xFF253614),
    onSecondaryContainer = Color(0xFFF1F6EA),
    tertiary = Color(0xFF5CE07B),
    onTertiary = Color(0xFF0A2411),
    tertiaryContainer = Color(0xFF13381E),
    onTertiaryContainer = Color(0xFF5CE07B),
    background = Color(0xFF0D110A),
    onBackground = Color(0xFFF1F6EA),
    surface = Color(0xFF0D110A),
    onSurface = Color(0xFFF1F6EA),
    surfaceVariant = Color(0xFF1F2918),
    onSurfaceVariant = Color(0xFF9DB08E),
    surfaceContainerLowest = Color(0xFF090C07),
    surfaceContainerLow = Color(0xFF151C10),
    surfaceContainer = Color(0xFF151C10),
    surfaceContainerHigh = Color(0xFF1F2918),
    surfaceContainerHighest = Color(0xFF2C3B22),
    outline = Color(0xFF556B45),
    outlineVariant = Color(0xFF2C3B22),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2D0A0A),
    errorContainer = Color(0xFF471616),
    onErrorContainer = Color(0xFFFF6B6B)
)

private val SignatureLimeBlackColorScheme = darkColorScheme(
    primary = Color(0xFFC3FF38),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1A240E),
    onPrimaryContainer = Color(0xFFC3FF38),
    secondary = Color(0xFFC3FF38),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF1A240E),
    onSecondaryContainer = Color(0xFFF5F5F5),
    tertiary = Color(0xFF5CE07B),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF0D2614),
    onTertiaryContainer = Color(0xFF5CE07B),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color(0xFFA3A3A3),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF0A0A0A),
    surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF262626),
    outline = Color(0xFF525252),
    outlineVariant = Color(0xFF262626),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF000000),
    errorContainer = Color(0xFF331010),
    onErrorContainer = Color(0xFFFF6B6B)
)

private val MetaShredShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    largeIncreased = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    extraExtraLarge = RoundedCornerShape(48.dp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MetaShredTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    fontChoice: FontChoice = FontChoice.GOOGLE_SANS_FLEX,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.BLACK -> true
    }
    val useBlack = themeMode == ThemeMode.BLACK

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useBlack) {
                dynamicDarkColorScheme(context).copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF0A0A0A),
                    surfaceContainer = Color(0xFF0A0A0A),
                    surfaceContainerHigh = Color(0xFF141414),
                    surfaceContainerHighest = Color(0xFF262626)
                )
            } else if (useDark) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
        }
        useBlack -> SignatureLimeBlackColorScheme
        useDark -> SignatureLimeDarkColorScheme
        else -> SignatureLimeLightColorScheme
    }

    val semanticColors = when {
        useBlack -> BlackSemanticColors
        useDark -> DarkSemanticColors
        else -> LightSemanticColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = MetaShredShapes,
            typography = buildMetaShredTypography(fontChoice),
            content = content
        )
    }
}
