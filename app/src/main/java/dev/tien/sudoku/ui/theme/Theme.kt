package dev.tien.sudoku.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.tien.sudoku.data.settings.ThemeMode
import dev.tien.sudoku.data.settings.VisualPalette

val LocalMotionEnabled = compositionLocalOf { true }

private val ClassicLight = lightColorScheme(
    primary = Color(0xFF2E6B62), onPrimary = Color.White,
    primaryContainer = Color(0xFFD8ECE5), onPrimaryContainer = Color(0xFF102522),
    secondary = Color(0xFF536B65), secondaryContainer = Color(0xFFE1ECE8),
    tertiary = Color(0xFF8C5716), tertiaryContainer = Color(0xFFFFDEA9),
    background = Color(0xFFF5F7F3), surface = Color(0xFFF5F7F3),
    surfaceVariant = Color(0xFFE8EDE8), onSurface = Color(0xFF202B2A),
    onSurfaceVariant = Color(0xFF45534F), outline = Color(0xFF687772),
    error = Color(0xFFBA1A1A), errorContainer = Color(0xFFFFDAD6),
)
private val ClassicDark = darkColorScheme(
    primary = Color(0xFF9BCFC0), onPrimary = Color(0xFF102522),
    primaryContainer = Color(0xFF355850), onPrimaryContainer = Color(0xFFD2EEE5),
    secondary = Color(0xFFA9C9BF), secondaryContainer = Color(0xFF354D46),
    tertiary = Color(0xFFE4B778), tertiaryContainer = Color(0xFF5D421E),
    background = Color(0xFF171E1D), surface = Color(0xFF171E1D),
    surfaceVariant = Color(0xFF293331), onSurface = Color(0xFFE2E9E5),
    onSurfaceVariant = Color(0xFFC0CBC6), outline = Color(0xFF9AA7A1),
    error = Color(0xFFFFB4AB), errorContainer = Color(0xFF93000A),
)
private val OceanLight = lightColorScheme(
    primary = Color(0xFF006A78), onPrimary = Color.White,
    primaryContainer = Color(0xFFB2EBF2), onPrimaryContainer = Color(0xFF001F24),
    secondary = Color(0xFF42666D), secondaryContainer = Color(0xFFC5E7EC),
    tertiary = Color(0xFF575D7E), tertiaryContainer = Color(0xFFDEE0FF),
    background = Color(0xFFF2FAFB), surface = Color(0xFFF2FAFB), surfaceVariant = Color(0xFFDCEBED),
    onSurface = Color(0xFF17292C), onSurfaceVariant = Color(0xFF3F565A), outline = Color(0xFF687E82),
)
private val OceanDark = darkColorScheme(
    primary = Color(0xFF62D8E8), onPrimary = Color(0xFF00363E),
    primaryContainer = Color(0xFF004F5A), onPrimaryContainer = Color(0xFFB2EBF2),
    secondary = Color(0xFFA9D0D6), secondaryContainer = Color(0xFF294A50),
    tertiary = Color(0xFFC1C4F5), tertiaryContainer = Color(0xFF3E4362),
    background = Color(0xFF101D20), surface = Color(0xFF101D20), surfaceVariant = Color(0xFF263639),
    onSurface = Color(0xFFDFEDEE), onSurfaceVariant = Color(0xFFBECCCE), outline = Color(0xFF89999B),
)
private val ForestLight = lightColorScheme(
    primary = Color(0xFF426834), onPrimary = Color.White,
    primaryContainer = Color(0xFFC2EBAE), onPrimaryContainer = Color(0xFF10200A),
    secondary = Color(0xFF56634A), secondaryContainer = Color(0xFFD9E8C9),
    tertiary = Color(0xFF776000), tertiaryContainer = Color(0xFFFFE17A),
    background = Color(0xFFF6F8EF), surface = Color(0xFFF6F8EF), surfaceVariant = Color(0xFFE6EBDC),
    onSurface = Color(0xFF20251C), onSurfaceVariant = Color(0xFF485044), outline = Color(0xFF737B6C),
)
private val ForestDark = darkColorScheme(
    primary = Color(0xFFA7D292), onPrimary = Color(0xFF19380F),
    primaryContainer = Color(0xFF2B501F), onPrimaryContainer = Color(0xFFC2EBAE),
    secondary = Color(0xFFBDCBB0), secondaryContainer = Color(0xFF3E4B34),
    tertiary = Color(0xFFE7C65C), tertiaryContainer = Color(0xFF564600),
    background = Color(0xFF171D14), surface = Color(0xFF171D14), surfaceVariant = Color(0xFF2D3528),
    onSurface = Color(0xFFE1E7D9), onSurfaceVariant = Color(0xFFC3CCBA), outline = Color(0xFF8D9783),
)
private val WarmLight = lightColorScheme(
    primary = Color(0xFF815500), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDEA6), onPrimaryContainer = Color(0xFF291800),
    secondary = Color(0xFF705B3E), secondaryContainer = Color(0xFFF9E0BB),
    tertiary = Color(0xFF8C4A3A), tertiaryContainer = Color(0xFFFFDAD1),
    background = Color(0xFFFFF8F0), surface = Color(0xFFFFF8F0), surfaceVariant = Color(0xFFF1E5D7),
    onSurface = Color(0xFF2B241B), onSurfaceVariant = Color(0xFF51483E), outline = Color(0xFF81766A),
)
private val WarmDark = darkColorScheme(
    primary = Color(0xFFFFB951), onPrimary = Color(0xFF452B00),
    primaryContainer = Color(0xFF634000), onPrimaryContainer = Color(0xFFFFDEA6),
    secondary = Color(0xFFDDC3A0), secondaryContainer = Color(0xFF51432D),
    tertiary = Color(0xFFFFB4A1), tertiaryContainer = Color(0xFF713629),
    background = Color(0xFF201A13), surface = Color(0xFF201A13), surfaceVariant = Color(0xFF373026),
    onSurface = Color(0xFFEDE1D3), onSurfaceVariant = Color(0xFFD0C4B5), outline = Color(0xFF9B8F7F),
)
private val ContrastLight = lightColorScheme(
    primary = Color(0xFF000000), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0E0), onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF222222), secondaryContainer = Color(0xFFEEEEEE),
    tertiary = Color(0xFF5A2600), tertiaryContainer = Color(0xFFFFDCC7),
    background = Color.White, surface = Color.White, surfaceVariant = Color(0xFFF1F1F1),
    onSurface = Color.Black, onSurfaceVariant = Color(0xFF222222), outline = Color(0xFF333333),
    error = Color(0xFFB00020), errorContainer = Color(0xFFFFDAD6),
)
private val ContrastDark = darkColorScheme(
    primary = Color.White, onPrimary = Color.Black,
    primaryContainer = Color(0xFF444444), onPrimaryContainer = Color.White,
    secondary = Color(0xFFE0E0E0), secondaryContainer = Color(0xFF333333),
    tertiary = Color(0xFFFFC49D), tertiaryContainer = Color(0xFF633000),
    background = Color.Black, surface = Color.Black, surfaceVariant = Color(0xFF1B1B1B),
    onSurface = Color.White, onSurfaceVariant = Color(0xFFE6E6E6), outline = Color(0xFFCCCCCC),
    error = Color(0xFFFFB4AB), errorContainer = Color(0xFF93000A),
)

@Composable
fun SudokuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: VisualPalette = VisualPalette.CLASSIC_LIGHT,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = when (palette) {
        VisualPalette.CLASSIC_LIGHT -> ClassicLight
        VisualPalette.CLASSIC_DARK -> ClassicDark
        VisualPalette.OCEAN -> if (dark) OceanDark else OceanLight
        VisualPalette.FOREST -> if (dark) ForestDark else ForestLight
        VisualPalette.WARM_PAPER -> if (dark) WarmDark else WarmLight
        VisualPalette.HIGH_CONTRAST -> if (dark) ContrastDark else ContrastLight
    }
    CompositionLocalProvider(LocalMotionEnabled provides !reducedMotion) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
