package io.github.artcraftandroid.capcraft.ui.common

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Radii
import io.github.artcraftandroid.capcraft.ui.Type
import kotlinx.coroutines.delay

/** Subtle tactile press feedback scaling any clickable surface down cleanly while held. */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
        label = "press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Consistent primary action button with tactile press feedback. */
@Composable
fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val fill = when {
        destructive && enabled -> Palette.Danger
        destructive -> Palette.Danger.copy(alpha = 0.42f)
        enabled -> Palette.Accent
        else -> Palette.Accent.copy(alpha = 0.36f)
    }
    val inkColor = when {
        destructive -> Color.White
        enabled -> Palette.OnAccent
        else -> Color.White.copy(alpha = 0.65f)
    }
    Box(
        modifier
            .height(46.dp)
            .pressScale(source, 0.97f)
            .clip(RoundedCornerShape(Radii.Button))
            .background(fill)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Type.BodyStrong.copy(color = inkColor, fontSize = 14.5.sp), maxLines = 1)
    }
}

/** Consistent secondary button matching NexCut's dark obsidian card style. */
@Composable
fun SecondaryButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Radii.Button)
    Box(
        modifier
            .height(46.dp)
            .pressScale(source, 0.97f)
            .clip(shape)
            .background(Palette.Card)
            .border(0.75.dp, Palette.HairlineSubtle, shape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = Type.BodyStrong.copy(
                color = if (enabled) Palette.Text else Palette.TextTertiary,
                fontSize = 14.5.sp,
            ),
            maxLines = 1,
        )
    }
}

/** A modern list of actions sliding smoothly up from the bottom, with a rounded Cancel footer. */
@Composable
fun ActionSheet(
    title: String? = null,
    body: String? = null,
    actions: List<Pair<String, () -> Unit>>,
    destructive: Set<String> = emptySet(),
    onDismiss: () -> Unit,
) {
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visibleState = shown,
            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
        ) {
            val sheetShape = RoundedCornerShape(topStart = Radii.Sheet, topEnd = Radii.Sheet)
            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(sheetShape)
                    .background(Palette.SurfaceElevated)
                    .border(0.75.dp, Palette.HairlineSubtle, sheetShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp),
            ) {
                // Sheet grabber handle
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp, bottom = 6.dp)
                        .size(38.dp, 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                )
                if (title != null || body != null) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                        title?.let { Text(it, style = Type.Title.copy(fontSize = 16.5.sp), maxLines = 1) }
                        body?.let {
                            Spacer(Modifier.height(5.dp))
                            Text(it, style = Type.Small)
                        }
                    }
                    Divider(Modifier.padding(horizontal = 16.dp))
                }
                Spacer(Modifier.height(6.dp))
                for ((label, action) in actions) {
                    val isDestructive = label in destructive
                    val rowSource = remember(label) { MutableInteractionSource() }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .pressScale(rowSource, 0.985f)
                            .clip(RoundedCornerShape(Radii.Button))
                            .background(if (isDestructive) Palette.DangerSoft else Color.Transparent)
                            .clickable(interactionSource = rowSource, indication = null) { onDismiss(); action() }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label,
                            style = Type.BodyStrong.copy(
                                color = if (isDestructive) Palette.Danger else Palette.Text,
                                fontWeight = if (isDestructive) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SecondaryButton(
                    label = "Cancelar",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(0.75.dp).background(Palette.HairlineSubtle))
}

/** A centred modern dialog with animated entry, optional content, and rounded Cancel / [confirm] buttons. */
@Composable
fun ConfirmDialog(
    text: String,
    confirm: String,
    destructive: Boolean = false,
    onDismiss: () -> Unit,
    content: (@Composable () -> Unit)? = null,
    onConfirm: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = shown,
            enter = fadeIn(tween(180)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.93f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.95f),
        ) {
            val dialogShape = RoundedCornerShape(Radii.Dialog)
            Column(
                Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .clip(dialogShape)
                    .background(Palette.SurfaceElevated)
                    .border(0.75.dp, Palette.HairlineStrong, dialogShape)
                    .padding(22.dp),
            ) {
                Text(
                    text,
                    style = Type.BodyStrong.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                content?.let {
                    Spacer(Modifier.height(16.dp))
                    it()
                }
                Spacer(Modifier.height(22.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                    PrimaryButton(confirm, Modifier.weight(1f), destructive = destructive, onClick = onConfirm)
                }
            }
        }
    }
}

/** A sleek floating toast notification that slides in smoothly near the bottom. */
@Composable
fun Toast(message: String?, bottom: androidx.compose.ui.unit.Dp = 104.dp, onGone: () -> Unit) {
    if (message == null) return
    val shown = remember(message) { MutableTransitionState(false).apply { targetState = true } }
    LaunchedEffect(message) {
        delay(2200)
        shown.targetState = false
        delay(220)
        onGone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = bottom),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visibleState = shown,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 2 },
        ) {
            val pillShape = RoundedCornerShape(Radii.Pill)
            Row(
                Modifier
                    .widthIn(max = 360.dp)
                    .clip(pillShape)
                    .background(Color(0xF01C2029))
                    .border(0.75.dp, Palette.HairlineStrong, pillShape)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Palette.Accent),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    message,
                    style = Type.Body.copy(color = Palette.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                    maxLines = 2,
                )
            }
        }
    }
}
