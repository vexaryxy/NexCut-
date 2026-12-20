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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlinx.coroutines.launch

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

private enum class AuthMode { LOGIN, REGISTER }

/**
 * Full-screen entry gate displayed immediately after the splash when no session is active.
 * Provides standard email & password login and registration only.
 */
@Composable
fun AuthGateScreen() {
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
                onSuccess = {
                    // MainActivity automatically routes to HomeScreen when NexCutAuth.isSignedIn becomes true.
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
fun AccountScreen(onBack: () -> Unit) {
    val user = NexCutAuth.user

    LaunchedEffect(Unit) {
        if (NexCutAuth.isSignedIn) NexCutAuth.refreshSession()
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
                Text("Cuenta", style = Type.Title, modifier = Modifier.weight(1f))
            }

            if (user == null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    AuthForms(onSuccess = onBack)
                }
            } else {
                SignedInAccountBody(
                    user = user,
                    onLogout = { NexCutAuth.logout() },
                )
            }
        }
    }
}

@Composable
private fun AuthForms(onSuccess: () -> Unit) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxWidth()) {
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
                            "Accede con tu correo electrónico y contraseña.",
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
                            label = if (NexCutAuth.busy) "Entrando..." else "Iniciar sesión",
                            enabled = !NexCutAuth.busy,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            errorMsg = null
                            if (email.trim().isEmpty() || password.isEmpty()) {
                                errorMsg = "Completa tu correo y contraseña."
                                return@PrimaryButton
                            }
                            scope.launch {
                                NexCutAuth.login(email.trim(), password)
                                    .onSuccess { onSuccess() }
                                    .onFailure { errorMsg = it.message }
                            }
                        }
                    }

                    AuthMode.REGISTER -> {
                        Text("Crear cuenta NEXCUT", style = Type.Title.copy(fontSize = 19.sp))
                        Text(
                            "Regístrate con tu correo electrónico y contraseña para empezar a editar.",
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
                            label = if (NexCutAuth.busy) "Creando cuenta..." else "Crear cuenta",
                            enabled = !NexCutAuth.busy && acceptedTerms,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            errorMsg = null
                            scope.launch {
                                NexCutAuth.register(name.trim(), email.trim(), password, acceptedTerms)
                                    .onSuccess { onSuccess() }
                                    .onFailure { errorMsg = it.message }
                            }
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
    onLogout: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val cardShape = RoundedCornerShape(Radii.Card)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Palette.SurfaceCard)
                .border(0.75.dp, Palette.HairlineStrong, cardShape)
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
                Glyph(LucideIcons.UserRound, Palette.Gold, size = 22.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(user.name, style = Type.Title.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(user.email, style = Type.Small, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
