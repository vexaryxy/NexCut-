package com.veyrion.nexcut.account

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.veyrion.nexcut.R
import com.veyrion.nexcut.ui.Glyph
import com.veyrion.nexcut.ui.LucideIcons
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Radii
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.common.PrimaryButton
import com.veyrion.nexcut.ui.common.SecondaryButton
import com.veyrion.nexcut.ui.common.pressScale
import kotlinx.coroutines.launch

/** Crisp custom NEXCOIN gold badge mark. */
@Composable
fun NexCoinMark(modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(r, r)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFE58F), Color(0xFFF5B700), Color(0xFFB37400)), c, r),
            r,
            c,
        )
        drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.7f), r * 0.72f, c, style = Stroke(width = r * 0.14f))
        drawLine(Color(0xFF4A2E00), Offset(r * 0.74f, r * 1.28f), Offset(r * 0.74f, r * 0.72f), strokeWidth = r * 0.16f)
        drawLine(Color(0xFF4A2E00), Offset(r * 0.74f, r * 0.72f), Offset(r * 1.26f, r * 1.28f), strokeWidth = r * 0.16f)
        drawLine(Color(0xFF4A2E00), Offset(r * 1.26f, r * 1.28f), Offset(r * 1.26f, r * 0.72f), strokeWidth = r * 0.16f)
    }
}

/** Minimal flame mark used in the Home streak badge and Rewards screen. */
@Composable
fun FlameStreakMark(modifier: Modifier = Modifier, size: Dp = 16.dp, active: Boolean = true) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val outer = Path().apply {
            moveTo(w * 0.52f, h * 0.04f)
            cubicTo(w * 0.76f, h * 0.28f, w * 0.92f, h * 0.50f, w * 0.84f, h * 0.76f)
            cubicTo(w * 0.78f, h * 0.94f, w * 0.62f, h * 0.98f, w * 0.50f, h * 0.98f)
            cubicTo(w * 0.30f, h * 0.98f, w * 0.14f, h * 0.84f, w * 0.16f, h * 0.62f)
            cubicTo(w * 0.18f, h * 0.44f, w * 0.30f, h * 0.32f, w * 0.36f, h * 0.22f)
            cubicTo(w * 0.38f, h * 0.32f, w * 0.44f, h * 0.38f, w * 0.48f, h * 0.36f)
            cubicTo(w * 0.48f, h * 0.24f, w * 0.50f, h * 0.14f, w * 0.52f, h * 0.04f)
            close()
        }
        drawPath(
            outer,
            if (active) Brush.verticalGradient(listOf(Color(0xFFFFD166), Color(0xFFFF7A18), Color(0xFFE63946)))
            else SolidColor(Color(0xFF6B707B)),
        )
        if (active) {
            val inner = Path().apply {
                moveTo(w * 0.50f, h * 0.48f)
                cubicTo(w * 0.64f, h * 0.60f, w * 0.68f, h * 0.78f, w * 0.50f, h * 0.90f)
                cubicTo(w * 0.34f, h * 0.78f, w * 0.38f, h * 0.60f, w * 0.50f, h * 0.48f)
                close()
            }
            drawPath(inner, Color(0xFFFFF3B0))
        }
    }
}

/**
 * Compact coin icon + NEXCOINS price badge placed directly inside tools, tiles, and export controls.
 * Shows a subtle green check when already paid for the current item/action to avoid duplicate charges.
 */
@Composable
fun CoinPriceBadge(
    price: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    paid: Boolean = false,
) {
    val bg = when {
        paid -> Color(0xCC0D2E1B)
        else -> Color(0xCC1B1608)
    }
    val border = when {
        paid -> Color(0xFF4ADE80).copy(alpha = 0.55f)
        else -> Palette.Gold.copy(alpha = 0.55f)
    }
    val textColor = when {
        paid -> Color(0xFF4ADE80)
        else -> Palette.Gold
    }
    Row(
        modifier
            .clip(RoundedCornerShape(Radii.Pill))
            .background(bg)
            .border(0.6.dp, border, RoundedCornerShape(Radii.Pill))
            .padding(
                horizontal = if (compact) 4.dp else 6.dp,
                vertical = if (compact) 1.5.dp else 2.5.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 3.5.dp),
    ) {
        if (paid) {
            Glyph(LucideIcons.Check, textColor, size = if (compact) 8.dp else 10.dp)
            Text(
                "OK",
                style = Type.Tiny.copy(
                    color = textColor,
                    fontSize = if (compact) 8.sp else 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = if (compact) 9.sp else 11.sp,
                ),
                maxLines = 1,
            )
        } else {
            NexCoinMark(size = if (compact) 9.dp else 11.dp)
            Text(
                "$price",
                style = Type.Tiny.copy(
                    color = textColor,
                    fontSize = if (compact) 8.5.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = if (compact) 9.5.sp else 11.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

/** Confirmation dialog displaying the exact NC price and current balance before a paid action. */
@Composable
fun ConfirmChargeDialog(
    title: String,
    price: Int,
    balance: Long,
    subtitle: String? = null,
    confirmLabel: String = "Continuar",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val enough = balance >= price.toLong()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, if (enough) Palette.Gold.copy(alpha = 0.4f) else Palette.Danger.copy(alpha = 0.45f), shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NexCoinMark(size = 28.dp)
                Column(Modifier.weight(1f)) {
                    Text(title, style = Type.Title.copy(fontSize = 17.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = Type.Caption.copy(color = Palette.TextSecondary), maxLines = 2)
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radii.Tile))
                    .background(Palette.SurfaceCard)
                    .border(0.75.dp, Palette.HairlineSubtle, RoundedCornerShape(Radii.Tile))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Coste de la acción", style = Type.Caption)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        NexCoinMark(size = 15.dp)
                        Text("${formatNc(price.toLong())} NC", style = Type.BodyStrong.copy(color = Palette.Gold, fontSize = 16.sp))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Tu saldo", style = Type.Caption)
                    Text(
                        "${formatNc(balance)} NC",
                        style = Type.BodyStrong.copy(
                            color = if (enough) Color.White else Palette.Danger,
                            fontSize = 14.sp,
                        ),
                    )
                }
            }
            if (!enough) {
                Text(
                    "No tienes suficientes NEXCOINS. Reclama tu recompensa diaria o completa misiones para ganar más NC.",
                    style = Type.Small.copy(color = Palette.Danger, lineHeight = 17.sp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                if (enough) {
                    PrimaryButton(confirmLabel, Modifier.weight(1f), onClick = onConfirm)
                } else {
                    PrimaryButton("Entendido", Modifier.weight(1f), onClick = onDismiss)
                }
            }
        }
    }
}

/** Compact Home header chip showing the daily streak. */
@Composable
fun StreakHeaderChip(streakDays: Int, canClaim: Boolean, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Radii.Pill)
    Row(
        Modifier
            .height(34.dp)
            .pressScale(src, 0.94f)
            .clip(shape)
            .background(if (canClaim) Color(0x33FF7A18) else Color.White.copy(alpha = 0.09f))
            .border(
                0.75.dp,
                if (canClaim) Color(0xFFFF9F43).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                shape,
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlameStreakMark(size = 14.dp, active = streakDays > 0 || canClaim)
        Spacer(Modifier.width(4.dp))
        Text(
            "$streakDays",
            style = Type.BodyStrong.copy(fontSize = 12.5.sp, color = Color.White),
            maxLines = 1,
        )
    }
}

/** Compact Home header pill showing current NEXCOINS balance. */
@Composable
fun CoinBalanceChip(balance: Long, signedIn: Boolean, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Radii.Pill)
    Row(
        Modifier
            .height(34.dp)
            .pressScale(src, 0.94f)
            .clip(shape)
            .background(Color(0xFF141720).copy(alpha = 0.88f))
            .border(0.75.dp, Palette.Gold.copy(alpha = 0.42f), shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NexCoinMark(size = 15.dp)
        Spacer(Modifier.width(5.dp))
        Text(
            if (signedIn) "${formatNcShort(balance)} NC" else "NC",
            style = Type.BodyStrong.copy(fontSize = 12.5.sp, color = Palette.Gold),
            maxLines = 1,
        )
    }
}

@Composable
internal fun NexCutTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    secret: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    var reveal by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(if (singleLine) 52.dp else 94.dp)
            .clip(shape)
            .background(if (focused) Palette.SurfaceElevated else Palette.SurfaceDark)
            .border(
                width = if (focused) 1.25.dp else 0.75.dp,
                color = if (focused) Palette.Accent else Palette.HairlineStrong,
                shape = shape,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
    ) {
        if (leadingIcon != null) {
            Glyph(
                leadingIcon,
                if (focused) Palette.Accent else Palette.TextTertiary,
                size = 18.dp,
            )
            Spacer(Modifier.width(10.dp))
        }
        Box(Modifier.weight(1f).padding(vertical = if (singleLine) 0.dp else 12.dp)) {
            if (value.isEmpty()) {
                Text(placeholder, style = Type.Body.copy(color = Palette.TextTertiary))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = Type.Body.copy(color = Palette.Text),
                singleLine = singleLine,
                cursorBrush = SolidColor(Palette.Accent),
                visualTransformation = if (secret && !reveal) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        if (secret) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { reveal = !reveal },
                contentAlignment = Alignment.Center,
            ) {
                Glyph(if (reveal) LucideIcons.EyeOff else LucideIcons.Eye, Palette.TextSecondary, size = 18.dp)
            }
        }
    }
}

private enum class AuthMode { LOGIN, REGISTER, FORGOT, RESET, ADMIN_SETUP }

/**
 * Full-screen entry gate displayed immediately after the splash when no session is active.
 * Contains zero external links or server URL configuration; signing in or registering
 * transitions automatically into HomeScreen.
 */
@Composable
fun AuthGateScreen() {
    val adminStatus = NexCutEconomy.adminStatus
    LaunchedEffect(Unit) { NexCutEconomy.loadAdminStatus() }

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Black),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Subtle ambient champagne-gold glow at top
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.14f)
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(Palette.Accent.copy(alpha = 0.15f), Color.Transparent),
                    center = c,
                    radius = size.width * 0.72f,
                ),
                radius = size.width * 0.72f,
                center = c,
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "NEXCUT",
                modifier = Modifier.size(86.dp),
            )
            Text(
                "NEXCUT",
                style = Type.Display.copy(
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 5.sp,
                ),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Inicia sesión o regístrate para entrar al editor",
                style = Type.Small.copy(color = Palette.TextSecondary, textAlign = TextAlign.Center),
            )
            Spacer(Modifier.height(22.dp))

            AuthForms(
                adminUnclaimed = adminStatus != null && !adminStatus.configured,
                adminEmail = adminStatus?.email ?: NexCutLocalStore.ADMIN_EMAIL,
                onSuccess = {
                    // MainActivity automatically routes to HomeScreen when NexCutEconomy.isSignedIn becomes true.
                },
            )

            Spacer(Modifier.height(22.dp))
            Text(
                "Copyright © 2026 VEYRION",
                style = Type.Caption.copy(color = Palette.TextTertiary, textAlign = TextAlign.Center),
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenAdmin: () -> Unit,
) {
    val user = NexCutEconomy.user
    val adminStatus = NexCutEconomy.adminStatus

    LaunchedEffect(Unit) {
        NexCutEconomy.loadAdminStatus()
        if (NexCutEconomy.isSignedIn) NexCutEconomy.refreshSession()
    }

    BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize().background(Palette.Black), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top bar (no server button or external links)
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Palette.SurfaceCard)
                        .border(0.75.dp, Palette.HairlineSubtle, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(LucideIcons.ChevronLeft, Palette.Text, size = 20.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text("Cuenta y NEXCOINS", style = Type.Title, modifier = Modifier.weight(1f))
            }

            if (user == null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    AuthForms(
                        adminUnclaimed = adminStatus != null && !adminStatus.configured,
                        adminEmail = adminStatus?.email ?: NexCutLocalStore.ADMIN_EMAIL,
                        onSuccess = onBack,
                    )
                }
            } else {
                SignedInAccountBody(
                    user = user,
                    onOpenRewards = onOpenRewards,
                    onOpenAdmin = onOpenAdmin,
                    onLogout = { NexCutEconomy.logout() },
                )
            }
        }
    }
}

@Composable
private fun AuthForms(
    adminUnclaimed: Boolean,
    adminEmail: String,
    onSuccess: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var resetCode by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxWidth()) {
        // Login / Register segmented tabs
        if (mode == AuthMode.LOGIN || mode == AuthMode.REGISTER) {
            val tabShape = RoundedCornerShape(12.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(tabShape)
                    .background(Palette.SurfaceDark)
                    .border(0.75.dp, Palette.HairlineSubtle, tabShape)
                    .padding(4.dp),
            ) {
                listOf(AuthMode.LOGIN to "Iniciar sesión", AuthMode.REGISTER to "Registrarse").forEach { (m, label) ->
                    val active = mode == m
                    Box(
                        Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) Palette.Accent else Color.Transparent)
                            .clickable {
                                mode = m
                                errorMsg = null
                                feedback = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = Type.BodyStrong.copy(
                                color = if (active) Palette.OnAccent else Palette.TextSecondary,
                                fontSize = 13.5.sp,
                            ),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { if (forward) it / 10 else -it / 10 }) togetherWith
                    (fadeOut(tween(140)) + slideOutHorizontally(tween(150)) { if (forward) -it / 12 else it / 12 })
            },
            label = "auth_mode",
        ) { cur ->
            val cardShape = RoundedCornerShape(18.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Palette.SurfaceCard)
                    .border(0.75.dp, Palette.HairlineStrong, cardShape)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (cur) {
                    AuthMode.LOGIN -> {
                        Text("Bienvenido de nuevo", style = Type.Title.copy(fontSize = 19.sp))
                        Text(
                            "Accede a tu cuenta, tu saldo NEXCOINS y tu racha diaria.",
                            style = Type.Small.copy(color = Palette.TextSecondary),
                        )
                        Spacer(Modifier.height(2.dp))
                        NexCutTextField(
                            value = email,
                            onValueChange = { email = it; errorMsg = null },
                            placeholder = "Correo electrónico",
                            keyboardType = KeyboardType.Email,
                            leadingIcon = LucideIcons.UserRound,
                        )
                        NexCutTextField(
                            value = password,
                            onValueChange = { password = it; errorMsg = null },
                            placeholder = "Contraseña",
                            secret = true,
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            leadingIcon = LucideIcons.Lock,
                        )
                        Spacer(Modifier.height(2.dp))
                        PrimaryButton(
                            label = if (NexCutEconomy.busy) "Entrando..." else "Iniciar sesión",
                            enabled = !NexCutEconomy.busy,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            errorMsg = null
                            if (email.trim().isEmpty() || password.isEmpty()) {
                                errorMsg = "Completa tu correo y contraseña."
                                return@PrimaryButton
                            }
                            scope.launch {
                                NexCutEconomy.login(email.trim(), password)
                                    .onSuccess { onSuccess() }
                                    .onFailure { errorMsg = it.message }
                            }
                        }
                        Text(
                            "¿Olvidaste tu contraseña?",
                            style = Type.Small.copy(color = Palette.Accent, fontWeight = FontWeight.Medium),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    mode = AuthMode.FORGOT
                                    errorMsg = null
                                    feedback = null
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }

                    AuthMode.REGISTER -> {
                        Text("Crear cuenta NEXCUT", style = Type.Title.copy(fontSize = 19.sp))
                        Text(
                            "Empieza con 2.500 NC diarios reclamables. La edición básica sigue siendo gratis.",
                            style = Type.Small.copy(color = Palette.TextSecondary),
                        )
                        Spacer(Modifier.height(2.dp))
                        NexCutTextField(
                            value = name,
                            onValueChange = { name = it; errorMsg = null },
                            placeholder = "Tu nombre",
                            leadingIcon = LucideIcons.UserRound,
                        )
                        NexCutTextField(
                            value = email,
                            onValueChange = { email = it; errorMsg = null },
                            placeholder = "Correo electrónico",
                            keyboardType = KeyboardType.Email,
                            leadingIcon = LucideIcons.FileText,
                        )
                        NexCutTextField(
                            value = password,
                            onValueChange = { password = it; errorMsg = null },
                            placeholder = "Contraseña (mín. 8 caracteres)",
                            secret = true,
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            leadingIcon = LucideIcons.Lock,
                        )

                        // Mandatory terms acceptance row
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { acceptedTerms = !acceptedTerms; errorMsg = null }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (acceptedTerms) Palette.Accent else Palette.SurfaceDark)
                                    .border(
                                        1.dp,
                                        if (acceptedTerms) Palette.Accent else Palette.HairlineStrong,
                                        RoundedCornerShape(6.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (acceptedTerms) Glyph(LucideIcons.Check, Palette.OnAccent, size = 14.dp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Acepto los términos y condiciones de NEXCUT",
                                style = Type.Small.copy(color = Palette.Text),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "Ver",
                                style = Type.Small.copy(color = Palette.Accent, fontWeight = FontWeight.SemiBold),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { showTerms = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        Spacer(Modifier.height(2.dp))
                        PrimaryButton(
                            label = if (NexCutEconomy.busy) "Creando cuenta..." else "Crear cuenta",
                            enabled = !NexCutEconomy.busy && acceptedTerms,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            errorMsg = null
                            scope.launch {
                                NexCutEconomy.register(name.trim(), email.trim(), password, acceptedTerms)
                                    .onSuccess { onSuccess() }
                                    .onFailure { errorMsg = it.message }
                            }
                        }
                    }

                    AuthMode.FORGOT -> {
                        Text("Recuperar contraseña", style = Type.Title.copy(fontSize = 19.sp))
                        Text(
                            "Introduce tu correo o solicita un código temporal de 6 dígitos al administrador desde el Panel Admin.",
                            style = Type.Small.copy(color = Palette.TextSecondary),
                        )
                        NexCutTextField(
                            value = email,
                            onValueChange = { email = it; errorMsg = null },
                            placeholder = "Correo electrónico",
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                            leadingIcon = LucideIcons.UserRound,
                        )
                        PrimaryButton(label = "Continuar con código", modifier = Modifier.fillMaxWidth().height(50.dp)) {
                            errorMsg = null
                            scope.launch {
                                NexCutEconomy.forgotPassword(email.trim())
                                    .onSuccess {
                                        feedback = it
                                        mode = AuthMode.RESET
                                    }
                                    .onFailure { errorMsg = it.message }
                            }
                        }
                        SecondaryButton("Volver", Modifier.fillMaxWidth()) {
                            errorMsg = null
                            feedback = null
                            mode = AuthMode.LOGIN
                        }
                    }

                    AuthMode.RESET -> {
                        Text("Restablecer contraseña", style = Type.Title.copy(fontSize = 19.sp))
                        NexCutTextField(
                            value = email,
                            onValueChange = { email = it; errorMsg = null },
                            placeholder = "Correo electrónico",
                            keyboardType = KeyboardType.Email,
                            leadingIcon = LucideIcons.UserRound,
                        )
                        NexCutTextField(
                            value = resetCode,
                            onValueChange = { resetCode = it.filter(Char::isDigit).take(6); errorMsg = null },
                            placeholder = "Código de 6 dígitos",
                            keyboardType = KeyboardType.Number,
                            leadingIcon = LucideIcons.Sparkles,
                        )
                        NexCutTextField(
                            value = password,
                            onValueChange = { password = it; errorMsg = null },
                            placeholder = "Nueva contraseña (mín. 8 caracteres)",
                            secret = true,
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            leadingIcon = LucideIcons.Lock,
                        )
                        PrimaryButton(label = "Cambiar contraseña", modifier = Modifier.fillMaxWidth().height(50.dp)) {
                            errorMsg = null
                            scope.launch {
                                NexCutEconomy.resetPassword(email.trim(), resetCode.trim(), password)
                                    .onSuccess {
                                        feedback = it
                                        password = ""
                                        resetCode = ""
                                        mode = AuthMode.LOGIN
                                    }
                                    .onFailure { errorMsg = it.message }
                            }
                        }
                        SecondaryButton("Volver", Modifier.fillMaxWidth()) {
                            errorMsg = null
                            feedback = null
                            mode = AuthMode.LOGIN
                        }
                    }

                    AuthMode.ADMIN_SETUP -> {
                        Text("Configurar administrador", style = Type.Title.copy(fontSize = 19.sp))
                        Text(
                            "Define por única vez la contraseña de la cuenta oficial $adminEmail. Se almacena cifrada en este dispositivo.",
                            style = Type.Small.copy(color = Palette.TextSecondary),
                        )
                        NexCutTextField(
                            value = password,
                            onValueChange = { password = it; errorMsg = null },
                            placeholder = "Contraseña de administrador (mín. 8)",
                            secret = true,
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            leadingIcon = LucideIcons.Lock,
                        )
                        PrimaryButton(
                            label = "Guardar y entrar como Admin",
                            enabled = !NexCutEconomy.busy,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            errorMsg = null
                            scope.launch {
                                NexCutEconomy.setupAdmin(password)
                                    .onSuccess { onSuccess() }
                                    .onFailure { errorMsg = it.message }
                            }
                        }
                        SecondaryButton("Cancelar", Modifier.fillMaxWidth()) {
                            errorMsg = null
                            feedback = null
                            mode = AuthMode.LOGIN
                        }
                    }
                }

                errorMsg?.let { msg ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Palette.Danger.copy(alpha = 0.14f))
                            .border(0.75.dp, Palette.Danger.copy(alpha = 0.38f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(LucideIcons.CircleX, Palette.Danger, size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(msg, style = Type.Small.copy(color = Palette.Danger))
                    }
                }
                feedback?.let { msg ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Palette.Accent.copy(alpha = 0.12f))
                            .border(0.75.dp, Palette.Accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(LucideIcons.CircleCheck, Palette.Accent, size = 16.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(msg, style = Type.Small.copy(color = Palette.Accent))
                    }
                }
            }
        }

        if (mode == AuthMode.LOGIN || mode == AuthMode.REGISTER) {
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Palette.SurfaceElevated)
                    .border(0.75.dp, Palette.Gold.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NexCoinMark(size = 28.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Reclama 2.500 NC diarios, mantén tu racha y usa tus monedas en cada herramienta y exportación.",
                    style = Type.Caption.copy(color = Palette.TextSecondary, lineHeight = 16.sp),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (adminUnclaimed && mode == AuthMode.LOGIN) {
            Spacer(Modifier.height(12.dp))
            SecondaryButton("Configurar contraseña inicial Admin", Modifier.fillMaxWidth()) {
                password = ""
                errorMsg = null
                feedback = null
                mode = AuthMode.ADMIN_SETUP
            }
        }
    }

    if (showTerms) {
        TermsDialog { showTerms = false }
    }
}

@Composable
private fun SignedInAccountBody(
    user: AccountUser,
    onOpenRewards: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Profile card
        val cardShape = RoundedCornerShape(Radii.Card)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Palette.SurfaceCard)
                .border(0.75.dp, Palette.HairlineSubtle, cardShape)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Palette.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(LucideIcons.UserRound, Palette.Accent, size = 22.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(user.name, style = Type.Title.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (user.isAdmin) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "ADMIN",
                            style = Type.Tiny.copy(color = Palette.OnAccent, fontWeight = FontWeight.Bold),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Palette.Gold)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(user.email, style = Type.Small, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Balance & streak card
        Row(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Brush.linearGradient(listOf(Color(0xFF1F1909), Palette.SurfaceCard)))
                .border(0.75.dp, Palette.Gold.copy(alpha = 0.32f), cardShape)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NexCoinMark(size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Saldo NEXCOINS", style = Type.Caption.copy(color = Palette.Gold))
                Text(
                    "${formatNc(user.balance)} NC",
                    style = Type.Display.copy(color = Color.White, fontSize = 26.sp),
                )
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(Radii.Pill))
                    .background(Color(0x33FF7A18))
                    .border(0.75.dp, Color(0xFFFF9F43).copy(alpha = 0.45f), RoundedCornerShape(Radii.Pill))
                    .clickable(onClick = onOpenRewards)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlameStreakMark(size = 15.dp, active = user.streakDays > 0)
                Spacer(Modifier.width(4.dp))
                Text("${user.streakDays} d", style = Type.BodyStrong.copy(fontSize = 13.sp))
            }
        }

        // Quick action
        PrimaryButton(
            label = if (user.canClaimDaily) "Reclamar 2.500 NC diarios" else "Recompensas y misiones",
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenRewards,
        )

        RewardCodesCard(
            compact = false,
            onMessage = { NexCutEconomy.lastNotice = it },
        )

        if (user.isAdmin) {
            val adminShape = RoundedCornerShape(Radii.Card)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(adminShape)
                    .background(Color(0x1FFFD166))
                    .border(0.75.dp, Palette.Gold.copy(alpha = 0.45f), adminShape)
                    .clickable(onClick = onOpenAdmin)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(LucideIcons.Sparkles, Palette.Gold, size = 20.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Panel de administración", style = Type.BodyStrong.copy(color = Palette.Gold))
                    Text("Usuarios, monedas, precios, misiones y eventos", style = Type.Caption.copy(color = Palette.TextSecondary))
                }
                Glyph(LucideIcons.ChevronRight, Palette.Gold, size = 18.dp)
            }
        }

        // Recent transactions
        Text("HISTORIAL DE NEXCOINS", style = Type.Section, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
        val txList = NexCutEconomy.transactions
        if (txList.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Palette.SurfaceCard)
                    .border(0.75.dp, Palette.HairlineSubtle, cardShape)
                    .padding(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Aún no tienes movimientos registrados.", style = Type.Small)
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Palette.SurfaceCard)
                    .border(0.75.dp, Palette.HairlineSubtle, cardShape),
            ) {
                txList.take(20).forEachIndexed { idx, tx ->
                    if (idx > 0) Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.HairlineSubtle))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tx.description, style = Type.BodyStrong.copy(fontSize = 13.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Saldo: ${formatNc(tx.balanceAfter)} NC · ${tx.createdAt.take(10)}", style = Type.Caption)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${if (tx.amount >= 0) "+" else ""}${formatNc(tx.amount)} NC",
                            style = Type.BodyStrong.copy(
                                color = if (tx.amount >= 0) Color(0xFF4ADE80) else Palette.Danger,
                                fontSize = 13.5.sp,
                            ),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        SecondaryButton("Cerrar sesión", Modifier.fillMaxWidth(), onClick = onLogout)
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun TermsDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Radii.Dialog)
        Column(
            Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(shape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineStrong, shape)
                .padding(20.dp),
        ) {
            Text("Términos y condiciones", style = Type.Title)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.height(300.dp).verticalScroll(rememberScrollState())) {
                Text(NEXCUT_TERMS_TEXT, style = Type.Small.copy(lineHeight = 19.sp, color = Palette.TextSecondary))
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Entendido", Modifier.fillMaxWidth(), onClick = onDismiss)
        }
    }
}
