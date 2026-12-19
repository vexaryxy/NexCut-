package io.github.artcraftandroid.capcraft.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** NexCut's palette: pure black surfaces, crisp dark elevation layers, and one cyan accent. */
object Palette {
    val Black = Color(0xFF000000)
    /** Deep obsidian backdrop for navigation bars and full-screen pickers. */
    val SurfaceDark = Color(0xFF090A0D)
    /** Primary elevated card surface used across Home, Projects, and Settings. */
    val SurfaceCard = Color(0xFF12141A)
    /** Higher-elevation surface for modal sheets, dialogs, and popups. */
    val SurfaceElevated = Color(0xFF191C24)
    /** Subtle light hairline border for cards, buttons, and sheets. */
    val HairlineSubtle = Color(0x18FFFFFF)
    /** Stronger hairline border for focused inputs and active outlines. */
    val HairlineStrong = Color(0x2BFFFFFF)
    /** The editor's chrome: top bar, timeline and dock. */
    val Chrome = Color(0xFF0D0D0D)
    /** Panels and sheets over the editor. */
    val Panel = Color(0xFF181A20)
    /** Cards and raised rows. */
    val Card = Color(0xFF20232B)
    val CardPressed = Color(0xFF2A2E38)
    val Divider = Color(0xFF262A33)
    val Accent = Color(0xFF00CAE0)
    /** Soft translucent cyan fill for active tab capsules and chips. */
    val AccentSoft = Color(0x2600CAE0)
    /** Words on the accent: the Export button's dark ink. */
    val OnAccent = Color(0xFF0A1418)
    /** Warm subtle festive highlight. */
    val Gold = Color(0xFFFFD166)
    /** Subtle festive ornament red. */
    val Ruby = Color(0xFFE63946)
    /** The editor's top part: top bar, preview surround and play bar. */
    val EditorTop = Color(0xFF141414)
    /** The timeline and the bottom bar under it. */
    val Timeline = Color(0xFF1A1C21)
    /** The bottom bar while a clip is selected, and the panels. */
    val DockSelected = Color(0xFF262626)
    /** The back button of a bottom bar level. */
    val DockBack = Color(0xFF3C3C3C)
    /** Labels and icons in the bottom bar. */
    val DockText = Color(0xFFD4D4D4)
    /** The resolution chip in the top bar. */
    val Chip = Color(0xFF292A2C)
    /** The "add audio" / "add text" rows and their tiles. */
    val HintRow = Color(0xFF262626)
    val HintIcon = Color(0xFF6B6B70)
    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA0A5B1)
    val TextTertiary = Color(0xFF6B707B)
    val Disabled = Color(0xFF4D5059)
    /** Timeline clip colours by row. */
    val TextClip = Color(0xFFE67300)
    /** Captions, a lighter amber than titles. */
    val CaptionClip = Color(0xFFDA9208)
    val EffectClip = Color(0xFF7E61EE)
    val FilterClip = Color(0xFFE36BBF)
    val StickerClip = Color(0xFFDCB108)
    val AudioClip = Color(0xFF2A5256)
    /** Beat marks on sound clips. */
    val Beat = Color(0xFFFFD60A)
    val AudioWave = Color(0xFF00B2C2)
    val OverlayClip = Color(0xFF2B2B2B)
    val Danger = Color(0xFFFF4D4F)
    val DangerSoft = Color(0x26FF4D4F)
}

/** Shared corner radii so cards, sheets, buttons, and inputs feel unified across the app. */
object Radii {
    val Card = 14.dp
    val Tile = 12.dp
    val Sheet = 22.dp
    val Dialog = 20.dp
    val Button = 12.dp
    val Input = 12.dp
    val Chip = 10.dp
    val Pill = 999.dp
}

object Type {
    val Display = TextStyle(color = Palette.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
    val Title = TextStyle(color = Palette.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp)
    val Section = TextStyle(color = Palette.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
    val Body = TextStyle(color = Palette.Text, fontSize = 14.5.sp)
    val BodyStrong = TextStyle(color = Palette.Text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
    val Small = TextStyle(color = Palette.TextSecondary, fontSize = 12.5.sp)
    val Caption = TextStyle(color = Palette.TextTertiary, fontSize = 11.5.sp)
    val Tiny = TextStyle(color = Palette.TextSecondary, fontSize = 10.sp)
    val DockLabel = TextStyle(color = Palette.Text, fontSize = 10.sp)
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
