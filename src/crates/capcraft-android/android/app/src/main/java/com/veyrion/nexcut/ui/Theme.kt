package com.veyrion.nexcut.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** NexCut's signature identity: obsidian matte surfaces, warm ivory ink, and brushed champagne gold. */
object Palette {
    val Black = Color(0xFF060608)
    /** Deep obsidian studio backdrop for navigation bars and full-screen pickers. */
    val SurfaceDark = Color(0xFF0B0B0F)
    /** Primary elevated card surface used across Home, Projects, and Settings. */
    val SurfaceCard = Color(0xFF121218)
    /** Higher-elevation surface for modal sheets, consoles, and dialogs. */
    val SurfaceElevated = Color(0xFF181820)
    /** Subtle architectural hairline border for cards and surfaces. */
    val HairlineSubtle = Color(0x1AFFFFFF)
    /** Brushed champagne gold hairline border for active frames and controls. */
    val HairlineStrong = Color(0x38D8B454)
    /** The editor's screening room chrome: top bar, monitor surround, and play bar. */
    val Chrome = Color(0xFF09090D)
    /** Panels and sheets over the editor. */
    val Panel = Color(0xFF14141C)
    /** Cards and raised rows. */
    val Card = Color(0xFF1A1A23)
    val CardPressed = Color(0xFF242430)
    val Divider = Color(0xFF24242E)
    /** Primary signature accent: brushed champagne gold. */
    val Accent = Color(0xFFD8B454)
    /** Soft translucent gold wash for active tab capsules and chips. */
    val AccentSoft = Color(0x24D8B454)
    /** Deep obsidian-espresso ink on champagne gold buttons. */
    val OnAccent = Color(0xFF120E04)
    /** Bright luminous champagne highlight. */
    val Gold = Color(0xFFF2D479)
    /** Subtle cinema ruby accent. */
    val Ruby = Color(0xFFC84B59)
    /** The editor's top screening stage. */
    val EditorTop = Color(0xFF09090E)
    /** Sunken obsidian timeline console bed. */
    val Timeline = Color(0xFF0E0E14)
    /** Raised studio command rail when a clip or group is active. */
    val DockSelected = Color(0xFF171720)
    /** Back trigger surface inside the studio rail. */
    val DockBack = Color(0xFF252530)
    /** Warm ivory ink for editor labels and icons. */
    val DockText = Color(0xFFE8E2D4)
    /** Resolution selector capsule surface. */
    val Chip = Color(0xFF1C1C26)
    /** Hint tracks and placeholders inside the timeline. */
    val HintRow = Color(0xFF181822)
    val HintIcon = Color(0xFF706B5E)
    val Text = Color(0xFFF8F5EE)
    val TextSecondary = Color(0xFFA8A295)
    val TextTertiary = Color(0xFF6E6A60)
    val Disabled = Color(0xFF47443D)
    /** Harmonious editorial cinema track colours. */
    val TextClip = Color(0xFFC97E2A)
    /** Captions in muted antique gold. */
    val CaptionClip = Color(0xFFA88D38)
    val EffectClip = Color(0xFF7E65BA)
    val FilterClip = Color(0xFFB85E7E)
    val StickerClip = Color(0xFFD8B454)
    val AudioClip = Color(0xFF1C3538)
    /** Beat marks on sound clips. */
    val Beat = Color(0xFFF2D479)
    val AudioWave = Color(0xFFD8B454)
    val OverlayClip = Color(0xFF24242E)
    val Danger = Color(0xFFE55353)
    val DangerSoft = Color(0x26E55353)
}

/** Shared corner radii tailored for NEXCUT's architectural studio aesthetic. */
object Radii {
    val Card = 16.dp
    val Tile = 13.dp
    val Sheet = 24.dp
    val Dialog = 22.dp
    val Button = 13.dp
    val Input = 13.dp
    val Chip = 10.dp
    val Pill = 999.dp
}

object Type {
    val Display = TextStyle(color = Palette.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
    val Title = TextStyle(color = Palette.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.15).sp)
    val Section = TextStyle(color = Palette.Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
    val Body = TextStyle(color = Palette.Text, fontSize = 14.5.sp)
    val BodyStrong = TextStyle(color = Palette.Text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
    val Small = TextStyle(color = Palette.TextSecondary, fontSize = 12.5.sp)
    val Caption = TextStyle(color = Palette.TextTertiary, fontSize = 11.5.sp)
    val Tiny = TextStyle(color = Palette.TextSecondary, fontSize = 10.sp)
    val DockLabel = TextStyle(color = Palette.DockText, fontSize = 10.sp, letterSpacing = 0.2.sp)
}

@Composable
fun NexCutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Accent,
            onPrimary = Palette.OnAccent,
            background = Palette.Black,
            surface = Palette.Panel,
            onSurface = Palette.Text,
            onBackground = Palette.Text,
        ),
        content = content,
    )
}
