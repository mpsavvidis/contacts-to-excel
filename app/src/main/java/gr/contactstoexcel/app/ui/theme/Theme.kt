package gr.contactstoexcel.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Γαλάζιο & Πράσινο — Aegean Sky & Fresh Mint Palette
val SkyBlue = Color(0xFF0284C7)
val SkyBlueBright = Color(0xFF0EA5E9)
val SkyBlueSoft = Color(0xFF38BDF8)
val SkyBlueContainer = Color(0xFFE0F2FE)
val OnSkyBlueContainer = Color(0xFF0C4A6E)

val TealBridge = Color(0xFF0D9488)
val TealContainer = Color(0xFFCCFBF1)

val EmeraldGreen = Color(0xFF059669)
val EmeraldBright = Color(0xFF10B981)
val EmeraldSoft = Color(0xFF34D399)
val EmeraldContainer = Color(0xFFD1FAE5)
val OnEmeraldContainer = Color(0xFF064E3B)

val AppBackground = Color(0xFFF2F9FB)
val CardSurface = Color(0xFFFFFFFF)
val SoftMintSurface = Color(0xFFECF8F5)
val SoftSkySurface = Color(0xFFEDF7FD)
val CardBorder = Color(0xFFCDE5EE)
val TextPrimary = Color(0xFF0F2937)
val TextSecondary = Color(0xFF4B6B7A)
val ErrorRed = Color(0xFFDC2626)

private val AppColorScheme = lightColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = SkyBlueContainer,
    onPrimaryContainer = OnSkyBlueContainer,
    secondary = EmeraldGreen,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = TealBridge,
    onTertiary = Color.White,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = Color(0xFF115E59),
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = SoftSkySurface,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    error = ErrorRed,
    onError = Color.White
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 23.sp,
        lineHeight = 29.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun ContactsToExcelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        content = content
    )
}
