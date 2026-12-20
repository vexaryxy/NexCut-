package com.veyrion.nexcut

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import com.veyrion.nexcut.engine.userMessage
import com.veyrion.nexcut.ui.NexCutTheme
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.editor.EditorScreen
import com.veyrion.nexcut.ui.home.HomeScreen
import kotlinx.coroutines.delay

/** Where the app is. */
sealed interface Screen {
    data object Home : Screen
    /** The editor on a project; [incoming] are files to add to its main track first. */
    data class Editor(val path: String, val incoming: List<Uri> = emptyList(), val then: String? = null) : Screen
}

class MainActivity : ComponentActivity() {
    /** Files shared to the app while it runs, for the home screen to turn into a project. */
    private val shared = mutableStateOf<List<Uri>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )
        super.onCreate(savedInstanceState)
        com.veyrion.nexcut.account.NexCutEconomy.init(applicationContext)
        shared.value = sharedUris(intent)
        val app = application as NexCutApplication
        setContent {
            NexCutTheme {
                var ready by remember { mutableStateOf<Result<Unit>?>(null) }
                var splashDone by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { ready = app.engine.await() }
                LaunchedEffect(Unit) {
                    delay(1250)
                    splashDone = true
                }
                Box(Modifier.fillMaxSize().background(Palette.Black)) {
                    val r = ready
                    if (r != null) {
                        r.fold(
                            onSuccess = { App(shared.value) { shared.value = emptyList() } },
                            onFailure = { Failed(it.userMessage) },
                        )
                    }
                    AnimatedVisibility(
                        visible = r == null || !splashDone || !com.veyrion.nexcut.account.NexCutEconomy.ready,
                        exit = fadeOut(animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)),
                    ) {
                        NexCutSplash()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        shared.value = sharedUris(intent)
    }

    private fun sharedUris(intent: Intent?): List<Uri> {
        intent ?: return emptyList()
        return when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> emptyList()
        }
    }
}

@Composable
private fun App(shared: List<Uri>, consumeShared: () -> Unit) {
    val signedIn = com.veyrion.nexcut.account.NexCutEconomy.isSignedIn
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    Box(Modifier.fillMaxSize().background(Palette.Black)) {
        AnimatedContent(
            targetState = if (!signedIn) null else screen,
            transitionSpec = {
                (fadeIn(tween(240, easing = FastOutSlowInEasing)) + scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.985f)) togetherWith
                    fadeOut(tween(180))
            },
            label = "app_screen",
        ) { s ->
            when (s) {
                null -> com.veyrion.nexcut.account.AuthGateScreen()
                Screen.Home -> HomeScreen(
                    shared = shared,
                    consumeShared = consumeShared,
                    open = { path, incoming, then -> screen = Screen.Editor(path, incoming, then) },
                )
                is Screen.Editor -> EditorScreen(
                    path = s.path,
                    incoming = s.incoming,
                    then = s.then,
                    close = { screen = Screen.Home },
                )
            }
        }
        com.veyrion.nexcut.ui.common.MediaPickerHost()
    }
}

@Composable
private fun NexCutSplash() {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val logoAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "splash_logo_alpha",
    )
    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.84f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "splash_logo_scale",
    )
    val wordAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 500, delayMillis = 220, easing = FastOutSlowInEasing),
        label = "splash_word_alpha",
    )
    val wordOffsetY by animateFloatAsState(
        targetValue = if (entered) 0f else 18f,
        animationSpec = tween(durationMillis = 520, delayMillis = 220, easing = FastOutSlowInEasing),
        label = "splash_word_offset",
    )

    val shimmer = rememberInfiniteTransition(label = "splash_fx")
    val barProgress by shimmer.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1200, easing = LinearEasing), RepeatMode.Restart),
        label = "splash_bar",
    )
    val glowPulse by shimmer.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splash_glow",
    )

    Box(Modifier.fillMaxSize().background(Palette.Black), contentAlignment = Alignment.Center) {
        // Subtle ambient winter glow + whisper-light drifting stars
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h * 0.47f)
            drawCircle(
                Brush.radialGradient(
                    listOf(Palette.Accent.copy(alpha = 0.14f * glowPulse), Color.Transparent),
                    center,
                    w * 0.48f,
                ),
                w * 0.48f,
                center,
            )
            // Delicate sparse four-point stars around the logo
            listOf(
                Triple(0.24f, 0.34f, 5f),
                Triple(0.76f, 0.38f, 4.5f),
                Triple(0.20f, 0.62f, 3.8f),
                Triple(0.80f, 0.60f, 4.2f),
            ).forEachIndexed { idx, (sx, sy, r) ->
                val a = 0.22f + 0.40f * ((idx % 2) * (1f - glowPulse) + (1 - idx % 2) * glowPulse)
                val cx = w * sx
                val cy = h * sy
                val inner = r * 0.28f
                val path = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + inner, cy - inner)
                    lineTo(cx + r, cy)
                    lineTo(cx + inner, cy + inner)
                    lineTo(cx, cy + r)
                    lineTo(cx - inner, cy + inner)
                    lineTo(cx - r, cy)
                    lineTo(cx - inner, cy - inner)
                    close()
                }
                drawPath(path, Color(0xFFFFF3C4).copy(alpha = a))
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "NexCut",
                modifier = Modifier
                    .size(144.dp)
                    .graphicsLayer {
                        alpha = logoAlpha
                        scaleX = logoScale
                        scaleY = logoScale
                    },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "NEXCUT",
                style = Type.Display.copy(
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 6.sp,
                ),
                modifier = Modifier.graphicsLayer {
                    alpha = wordAlpha
                    translationY = wordOffsetY
                },
            )
            Spacer(Modifier.height(18.dp))
            // Minimal animated loading hairline
            Box(
                Modifier
                    .width(92.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .graphicsLayer { alpha = wordAlpha },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val seg = size.width * 0.42f
                    val startX = (size.width + seg) * barProgress - seg
                    drawLine(
                        color = Palette.Accent,
                        start = Offset(startX.coerceIn(0f, size.width), size.height / 2f),
                        end = Offset((startX + seg).coerceIn(0f, size.width), size.height / 2f),
                        strokeWidth = size.height,
                    )
                }
            }
        }
    }
}

@Composable
private fun Failed(message: String) {
    Box(Modifier.fillMaxSize().background(Palette.Black).padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            "No se pudo iniciar el editor: $message",
            style = Type.Body.copy(textAlign = TextAlign.Center, color = Palette.TextSecondary),
        )
    }
}
