package io.github.artcraftandroid.capcraft

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import io.github.artcraftandroid.capcraft.engine.userMessage
import io.github.artcraftandroid.capcraft.ui.NexCutTheme
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.editor.EditorScreen
import io.github.artcraftandroid.capcraft.ui.home.HomeScreen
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
        shared.value = sharedUris(intent)
        val app = application as CapCraftApplication
        setContent {
            NexCutTheme {
                var ready by remember { mutableStateOf<Result<Unit>?>(null) }
                var splashDone by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { ready = app.engine.await() }
                LaunchedEffect(Unit) {
                    delay(1100)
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
                        visible = r == null || !splashDone,
                        exit = fadeOut(animationSpec = tween(durationMillis = 300)),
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
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    Box(Modifier.fillMaxSize()) {
        when (val s = screen) {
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
        io.github.artcraftandroid.capcraft.ui.common.MediaPickerHost()
    }
}

@Composable
private fun NexCutSplash() {
    Box(Modifier.fillMaxSize().background(Palette.Black), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = "NexCut",
            modifier = Modifier.size(168.dp).background(Palette.Black),
        )
    }
}

@Composable
private fun Failed(message: String) {
    Box(Modifier.fillMaxSize().background(Palette.Black), contentAlignment = Alignment.Center) {
        Text("No se pudo iniciar el editor: $message", style = Type.Body)
    }
}
