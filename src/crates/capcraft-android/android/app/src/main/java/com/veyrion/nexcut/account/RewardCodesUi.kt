package com.veyrion.nexcut.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.veyrion.nexcut.ui.Glyph
import com.veyrion.nexcut.ui.LucideIcons
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Radii
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.common.PrimaryButton
import com.veyrion.nexcut.ui.common.SecondaryButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * In-app NEXCOINS Reward Code Generator & Redeemer card.
 * Hides both action buttons while the user is in their random cooldown window (1–10 days)
 * and renders a live countdown showing remaining days and hours.
 */
@Composable
fun RewardCodesCard(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onMessage: (String) -> Unit,
) {
    if (!NexCutEconomy.isSignedIn) return

    val status = NexCutEconomy.codeStatus
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var showRedeemDialog by remember { mutableStateOf(false) }
    var celebrationResult by remember { mutableStateOf<CodeRedeemResult?>(null) }
    var copiedFlash by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        if (NexCutEconomy.codeStatus == null) {
            NexCutEconomy.refreshCodeStatus()
        }
    }

    // Live countdown tick while a cooldown deadline is active.
    val cooldownUntil = status?.cooldownUntilMs
    LaunchedEffect(cooldownUntil) {
        if (cooldownUntil == null) return@LaunchedEffect
        var current = System.currentTimeMillis()
        nowMs = current
        while (current < cooldownUntil) {
            val remaining = cooldownUntil - current
            val stepMs = if (remaining < 120_000L) 1_000L else 30_000L
            delay(stepMs)
            current = System.currentTimeMillis()
            nowMs = current
        }
        NexCutEconomy.refreshCodeStatus()
    }

    LaunchedEffect(copiedFlash) {
        if (copiedFlash) {
            delay(1_800L)
            copiedFlash = false
        }
    }

    val remainingMs = if (cooldownUntil != null && cooldownUntil > nowMs) cooldownUntil - nowMs else 0L
    val inCooldown = remainingMs > 0L
    val activeCode = if (inCooldown) null else status?.activeCode

    val cardShape = RoundedCornerShape(Radii.Card)
    val borderColor = when {
        inCooldown -> Palette.HairlineStrong
        activeCode != null -> Palette.Gold.copy(alpha = 0.48f)
        else -> Palette.Accent.copy(alpha = 0.34f)
    }
    val bgBrush = when {
        inCooldown -> Brush.linearGradient(listOf(Color(0xFF14151C), Color(0xFF0E1015)))
        else -> Brush.linearGradient(listOf(Color(0xFF0F1922), Color(0xFF14131A)))
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(bgBrush)
            .border(0.75.dp, borderColor, cardShape)
            .padding(if (compact) 13.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 9.dp else 12.dp),
    ) {
        // Header row
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .size(if (compact) 32.dp else 38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (inCooldown) Color.White.copy(alpha = 0.06f) else Palette.Gold.copy(alpha = 0.14f))
                    .border(
                        0.75.dp,
                        if (inCooldown) Palette.HairlineSubtle else Palette.Gold.copy(alpha = 0.35f),
                        RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(
                    if (inCooldown) LucideIcons.Lock else LucideIcons.Sparkles,
                    if (inCooldown) Palette.TextSecondary else Palette.Gold,
                    size = if (compact) 16.dp else 18.dp,
                )
            }
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Códigos NEXCOINS",
                        style = Type.BodyStrong.copy(fontSize = if (compact) 13.5.sp else 15.sp, color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (NexCutEconomy.isAdmin && !inCooldown) {
                        Text(
                            "10K+",
                            style = Type.Tiny.copy(color = Palette.OnAccent, fontWeight = FontWeight.Bold, fontSize = 8.5.sp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Palette.Gold)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    if (inCooldown) {
                        "Nuevo ciclo disponible al terminar la espera"
                    } else if (NexCutEconomy.isAdmin) {
                        "Privilegio Admin: mínimo 10.000 NC por código"
                    } else {
                        "Genera un código único y gana desde 5.000 NC"
                    },
                    style = Type.Caption.copy(color = Palette.TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (inCooldown) {
            // Cooldown state: both Generate & Redeem buttons are intentionally hidden.
            val (days, hours, minutes) = splitRemaining(remainingMs)
            val countdownText = formatCountdown(days, hours, minutes)
            val cooldownShape = RoundedCornerShape(12.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(cooldownShape)
                    .background(Color(0xFF1A1C25))
                    .border(0.75.dp, Palette.Gold.copy(alpha = 0.25f), cooldownShape)
                    .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "PRÓXIMO CÓDIGO EN",
                        style = Type.Tiny.copy(color = Palette.TextTertiary, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        countdownText,
                        style = Type.Title.copy(
                            color = Palette.Gold,
                            fontSize = if (compact) 17.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CountdownUnit("${days}d", "días")
                    CountdownUnit("${hours}h", "horas")
                }
            }
        } else {
            // Generated code display + copy action (shown only before redeeming)
            AnimatedVisibility(
                visible = activeCode != null,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180)),
            ) {
                val codeText = activeCode?.code.orEmpty()
                val codeShape = RoundedCornerShape(12.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(codeShape)
                        .background(Color(0xFF1B170A))
                        .border(0.9.dp, Palette.Gold.copy(alpha = 0.5f), codeShape)
                        .padding(horizontal = 12.dp, vertical = if (compact) 9.dp else 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "TU CÓDIGO GENERADO",
                            style = Type.Tiny.copy(color = Palette.Gold.copy(alpha = 0.85f), letterSpacing = 0.8.sp),
                        )
                        Text(
                            codeText,
                            style = Type.BodyStrong.copy(
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontSize = if (compact) 14.5.sp else 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (copiedFlash) Color(0xFF1A3A24) else Palette.Gold)
                            .clickable {
                                clipboard.setText(AnnotatedString(codeText))
                                copiedFlash = true
                                onMessage("Código copiado: $codeText")
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Glyph(
                            if (copiedFlash) LucideIcons.Check else LucideIcons.Copy,
                            if (copiedFlash) Color(0xFF4ADE80) else Palette.OnAccent,
                            size = 13.dp,
                        )
                        Text(
                            if (copiedFlash) "Copiado" else "Copiar",
                            style = Type.Tiny.copy(
                                color = if (copiedFlash) Color(0xFF4ADE80) else Palette.OnAccent,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }

            // Two required buttons: Generar código & Canjear código
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PrimaryButton(
                    label = if (activeCode != null) "Ver código" else "Generar código",
                    enabled = !NexCutEconomy.busy,
                    modifier = Modifier.weight(1f).height(if (compact) 42.dp else 46.dp),
                ) {
                    if (activeCode != null) {
                        clipboard.setText(AnnotatedString(activeCode.code))
                        copiedFlash = true
                        onMessage("Ya tienes un código activo (${activeCode.code}). Copiado.")
                        return@PrimaryButton
                    }
                    scope.launch {
                        NexCutEconomy.generateCode()
                            .onSuccess { st ->
                                val c = st.activeCode?.code
                                if (c != null) onMessage("Código listo: $c. ¡Canjéalo para ver tu premio!")
                            }
                            .onFailure { err ->
                                onMessage(err.message ?: "No se pudo generar el código.")
                            }
                    }
                }

                Box(
                    Modifier
                        .weight(1f)
                        .height(if (compact) 42.dp else 46.dp)
                        .clip(RoundedCornerShape(Radii.Control))
                        .background(Palette.Gold.copy(alpha = 0.14f))
                        .border(0.9.dp, Palette.Gold.copy(alpha = 0.55f), RoundedCornerShape(Radii.Control))
                        .clickable(enabled = !NexCutEconomy.busy) { showRedeemDialog = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Canjear código",
                        style = Type.BodyStrong.copy(
                            color = Palette.Gold,
                            fontSize = if (compact) 13.sp else 14.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    if (showRedeemDialog) {
        RedeemCodeDialog(
            suggestedCode = activeCode?.code,
            onDismiss = { showRedeemDialog = false },
            onRedeemed = { result ->
                showRedeemDialog = false
                celebrationResult = result
            },
        )
    }

    celebrationResult?.let { res ->
        CodeRewardCelebrationDialog(
            result = res,
            onDismiss = { celebrationResult = null },
        )
    }
}

@Composable
private fun CountdownUnit(value: String, label: String) {
    Column(
        Modifier
            .widthIn(min = 42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.6.dp, Palette.HairlineSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = Type.BodyStrong.copy(color = Color.White, fontSize = 13.sp))
        Text(label, style = Type.Tiny.copy(color = Palette.TextTertiary, fontSize = 8.5.sp))
    }
}

@Composable
private fun RedeemCodeDialog(
    suggestedCode: String?,
    onDismiss: () -> Unit,
    onRedeemed: (CodeRedeemResult) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf(suggestedCode.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(22.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.Gold.copy(alpha = 0.4f), shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NexCoinMark(size = 28.dp)
                Column(Modifier.weight(1f)) {
                    Text("Canjear código", style = Type.Title.copy(fontSize = 18.sp))
                    Text("Introduce tu código XXXX-XXXX-XXXX", style = Type.Caption.copy(color = Palette.TextSecondary))
                }
            }

            // Styled uppercase monospace code input
            val fieldShape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(fieldShape)
                    .background(Palette.SurfaceDark)
                    .border(1.dp, Palette.Gold.copy(alpha = 0.45f), fieldShape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (input.isEmpty()) {
                    Text(
                        "7HK8-19KS-SL90",
                        style = Type.BodyStrong.copy(
                            color = Palette.TextTertiary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            letterSpacing = 1.6.sp,
                        ),
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(14)
                        input = cleaned
                        errorMsg = null
                    },
                    textStyle = Type.BodyStrong.copy(
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        letterSpacing = 1.6.sp,
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(Palette.Gold),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Quick chips: Paste from clipboard / Use generated code
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickCodeChip(LucideIcons.Copy, "Pegar") {
                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                    if (clip.isNotEmpty()) {
                        input = clip.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(14)
                        errorMsg = null
                    }
                }
                if (!suggestedCode.isNullOrBlank() && input != suggestedCode) {
                    QuickCodeChip(LucideIcons.Shuffle, "Usar generado") {
                        input = suggestedCode
                        errorMsg = null
                    }
                }
            }

            errorMsg?.let { msg ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Palette.Danger.copy(alpha = 0.14f))
                        .border(0.75.dp, Palette.Danger.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Glyph(LucideIcons.CircleX, Palette.Danger, size = 15.dp)
                    Text(msg, style = Type.Small.copy(color = Palette.Danger))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton(
                    label = if (NexCutEconomy.busy) "Canjeando..." else "Canjear",
                    enabled = !NexCutEconomy.busy && input.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    errorMsg = null
                    scope.launch {
                        NexCutEconomy.redeemCode(input.trim())
                            .onSuccess(onRedeemed)
                            .onFailure { errorMsg = it.message ?: "No se pudo canjear el código." }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCodeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(Radii.Pill))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.75.dp, Palette.HairlineSubtle, RoundedCornerShape(Radii.Pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Glyph(icon, Palette.Accent, size = 12.dp)
        Text(label, style = Type.Tiny.copy(color = Color.White, fontWeight = FontWeight.SemiBold))
    }
}

/**
 * Celebration dialog displayed immediately after a code is redeemed.
 * Rewards >= 10.000 NC trigger a golden pulsing glow, animated scale-in emblem,
 * and sparkling Canvas particle burst.
 */
@Composable
fun CodeRewardCelebrationDialog(
    result: CodeRedeemResult,
    onDismiss: () -> Unit,
) {
    val isMajor = result.rewardNc >= 10_000L
    val isEpic = result.rewardNc >= 15_000L

    val popScale = remember { Animatable(0.45f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(result.code) {
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = if (isMajor) Spring.DampingRatioMediumBouncy else Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    LaunchedEffect(result.code, isMajor) {
        if (isMajor) {
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
            )
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "reward_glow")
    val glowPulse by pulseTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_scale",
    )

    val particles = remember(result.code) {
        List(28) { idx ->
            val angle = (idx.toDouble() / 28.0) * 2.0 * PI + (idx % 3) * 0.08
            val speed = 0.45f + ((idx * 17) % 10) * 0.06f
            val color = when (idx % 4) {
                0 -> Color(0xFFFFD166)
                1 -> Color(0xFF00CAE0)
                2 -> Color(0xFFFFF3B0)
                else -> Color(0xFFFF9F43)
            }
            Triple(angle, speed, color)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Box(
            Modifier
                .padding(22.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(shape)
                .background(
                    if (isMajor) Brush.verticalGradient(listOf(Color(0xFF241A07), Color(0xFF10131A)))
                    else Brush.verticalGradient(listOf(Color(0xFF0D1D24), Color(0xFF10131A))),
                )
                .border(
                    width = if (isMajor) 1.25.dp else 0.75.dp,
                    color = if (isMajor) Palette.Gold.copy(alpha = 0.7f) else Palette.Accent.copy(alpha = 0.45f),
                    shape = shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isMajor) {
                Canvas(Modifier.matchParentSize()) {
                    val center = Offset(size.width * 0.5f, size.height * 0.30f)
                    val baseR = size.minDimension * 0.42f * glowPulse
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Palette.Gold.copy(alpha = if (isEpic) 0.34f else 0.24f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = baseR,
                        ),
                        radius = baseR,
                        center = center,
                    )
                    val p = burstProgress.value
                    if (p in 0.01f..0.99f) {
                        val alpha = (1f - p).coerceIn(0f, 1f)
                        particles.forEach { (angle, speed, color) ->
                            val dist = p * size.minDimension * 0.62f * speed
                            val pt = Offset(
                                x = center.x + (cos(angle) * dist).toFloat(),
                                y = center.y + (sin(angle) * dist).toFloat(),
                            )
                            val radius = (3.5.dp.toPx() * (1f - p * 0.55f)).coerceAtLeast(1f)
                            drawCircle(color = color.copy(alpha = alpha), radius = radius, center = pt)
                            drawLine(
                                color = color.copy(alpha = alpha * 0.55f),
                                start = Offset(
                                    center.x + (cos(angle) * (dist - 10f).coerceAtLeast(0f)).toFloat(),
                                    center.y + (sin(angle) * (dist - 10f).coerceAtLeast(0f)).toFloat(),
                                ),
                                end = pt,
                                strokeWidth = 2f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isMajor) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(Radii.Pill))
                            .background(Palette.Gold)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Glyph(LucideIcons.Star, Palette.OnAccent, size = 12.dp)
                        Text(
                            if (isEpic) "RECOMPENSA ESPECIAL" else "¡RECOMPENSA MAYOR!",
                            style = Type.Tiny.copy(
                                color = Palette.OnAccent,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                            ),
                        )
                    }
                }

                Box(
                    Modifier
                        .size(78.dp)
                        .scale(popScale.value),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isMajor) {
                        Canvas(Modifier.size(78.dp)) {
                            drawCircle(
                                color = Palette.Gold.copy(alpha = 0.45f),
                                radius = size.minDimension * 0.48f,
                                style = Stroke(width = 2.dp.toPx()),
                            )
                        }
                    }
                    NexCoinMark(size = 62.dp)
                }

                Text(
                    "+${formatNc(result.rewardNc)} NC",
                    style = Type.Display.copy(
                        color = if (isMajor) Palette.Gold else Color.White,
                        fontSize = if (isMajor) 34.sp else 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.scale(popScale.value),
                )

                Text(
                    "Código ${result.code} canjeado con éxito",
                    style = Type.Small.copy(
                        color = Palette.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                    ),
                )

                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radii.Tile))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(0.75.dp, Palette.HairlineSubtle, RoundedCornerShape(Radii.Tile))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Nuevo saldo", style = Type.Caption)
                        Text("${formatNc(result.balance)} NC", style = Type.BodyStrong.copy(color = Palette.Gold))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Próximo ciclo", style = Type.Caption)
                        Text(
                            "${result.cooldownDays} ${if (result.cooldownDays == 1) "día" else "días"}",
                            style = Type.BodyStrong.copy(color = Color.White),
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                PrimaryButton("¡Genial!", Modifier.fillMaxWidth(), onClick = onDismiss)
            }
        }
    }
}

private fun splitRemaining(ms: Long): Triple<Long, Long, Long> {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val minutes = totalMinutes % 60L
    return Triple(days, hours, minutes)
}

private fun formatCountdown(days: Long, hours: Long, minutes: Long): String = when {
    days > 0L -> "$days ${if (days == 1L) "día" else "días"}, $hours h"
    hours > 0L -> "$hours h, $minutes min"
    else -> "$minutes min"
}
