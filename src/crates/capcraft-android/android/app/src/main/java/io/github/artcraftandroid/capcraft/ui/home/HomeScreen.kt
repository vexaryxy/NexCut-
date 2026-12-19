package io.github.artcraftandroid.capcraft.ui.home

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.artcraftandroid.capcraft.core.ProjectSummary
import io.github.artcraftandroid.capcraft.core.createProject
import io.github.artcraftandroid.capcraft.core.deleteProject
import io.github.artcraftandroid.capcraft.core.listTrash
import io.github.artcraftandroid.capcraft.core.restoreProject
import io.github.artcraftandroid.capcraft.core.trashProject
import io.github.artcraftandroid.capcraft.core.duplicateProject
import io.github.artcraftandroid.capcraft.core.listProjects
import io.github.artcraftandroid.capcraft.core.renameProject
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.clock
import io.github.artcraftandroid.capcraft.engine.userMessage
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.MaterialIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import io.github.artcraftandroid.capcraft.ui.common.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The home screens' colours: light, as the reference's are, or dark while the phone is in dark mode.
 * The editor is dark either way.
 */
private class HomeColors(
    val dark: Boolean,
    val Background: Color,
    val Ink: Color,
    /** A glyph on an [Ink] square. */
    val OnInk: Color,
    val Muted: Color,
    val Hairline: Color,
    val Tile: Color,
    /** The create cards over the picture. */
    val Card: Color,
    /** Sheets and dialogs over the tabs. */
    val Sheet: Color,
    /** Text fields and Cancel buttons. */
    val Field: Color,
    /** The handle at the top of a sheet. */
    val Grabber: Color,
    /** Tick rings, the clear button and small rules. */
    val Ring: Color,
    /** The card at the end of the recent strip. */
    val More: Color,
    /** The tools pages' wash, top to bottom, and their round buttons. */
    val Wash: List<Color>,
    val Round: Color,
)

private val LightHome = HomeColors(
    dark = false,
    Background = Color.White,
    Ink = Color(0xFF161823),
    OnInk = Color.White,
    Muted = Color(0xFF8A8B91),
    Hairline = Color(0xFFECECEE),
    Tile = Color(0xFFF1F1F3),
    Card = Color(0xC7FFFFFF),
    Sheet = Color.White,
    Field = Color(0xFFF1F2F4),
    Grabber = Color(0xFFDADADD),
    Ring = Color(0xFFC4C4C8),
    More = Color(0xFFC6D1DB),
    Wash = listOf(Color(0xFFA6D3F2), Color(0xFFDDE3E8)),
    Round = Color(0xFFEFF2F5),
)

/** The same pages in the editor's blacks and greys. */
private val DarkHome = HomeColors(
    dark = true,
    Background = Palette.Black,
    Ink = Palette.Text,
    OnInk = Palette.Black,
    Muted = Color(0xFF9A9BA1),
    Hairline = Palette.Divider,
    Tile = Palette.Card,
    Card = Color(0xC71A1A1A),
    Sheet = Palette.Panel,
    Field = Palette.CardPressed,
    Grabber = Palette.DockBack,
    Ring = Color(0xFF5C5C60),
    More = Palette.CardPressed,
    Wash = listOf(Color(0xFF15293A), Color(0xFF0B0B0D)),
    Round = Color(0xFF262A30),
)

private val Home: HomeColors
    @Composable @ReadOnlyComposable get() = DarkHome

@Composable
@ReadOnlyComposable
private fun ink(size: Float, weight: FontWeight = FontWeight.Normal, color: Color = Home.Ink) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight)

/** A new project's title: the date and a count for the day, as phone editors name new drafts ("1016-02"). */
private fun newProjectName(existing: List<ProjectSummary>): String {
    val day = SimpleDateFormat("MMdd", Locale.US).format(Date())
    val used = existing.mapNotNull { Regex("^$day-(\\d+)$").find(it.name)?.groupValues?.get(1)?.toIntOrNull() }
    return "%s-%02d".format(Locale.US, day, (used.maxOrNull() ?: 0) + 1)
}

/** A home shortcut: the tool that opens on the media picked for it. */
private class Shortcut(val id: String, val label: String, val icon: ImageVector, val videoOnly: Boolean = true)

/**
 * The home tools, in the order the reference lists the ones that work on the phone alone. Shoot and
 * record hands over to the phone's camera; Audio tools opens a list of its own.
 */
private val SHORTCUTS = listOf(
    Shortcut("autocut", "AutoCut", LucideIcons.Clapperboard, videoOnly = false),
    Shortcut("retouch", "Retocar", LucideIcons.Smile, videoOnly = false),
    Shortcut("phototools", "Fotos", LucideIcons.Image, videoOnly = false),
    Shortcut("camera", "Grabar vídeo", LucideIcons.Camera),
    Shortcut("enhance", "Automejora", LucideIcons.WandSparkles, videoOnly = false),
    Shortcut("cover", "Portada", LucideIcons.ImagePlay),
    Shortcut("captions", "Subtítulos", LucideIcons.Captions),
    Shortcut("removebg", "Quitar fondo", LucideIcons.UserRoundX, videoOnly = false),
    Shortcut("speed", "Velocidad", LucideIcons.Gauge),
    Shortcut("audiotools", "Audio", LucideIcons.AudioLines),
)

/** Photo tools' list: each a tool, with what it does in a line. */
private val PHOTO_TOOLS = listOf(
    Triple("collage", "Collage", "Combina de dos a nueve fotos o vídeos."),
    Triple("lighting", "Luz inteligente", "Ilumina una foto oscura con un toque."),
    Triple("framecapture", "Capturar fotograma", "Guarda un instante de un vídeo como foto."),
)

/** Audio tools' list: each a tool the picked video opens on, with what it does in a line. */
private val AUDIO_TOOLS = listOf(
    Triple("record", "Grabar", "Graba tu voz sobre un vídeo mientras se reproduce."),
    Triple("noise", "Reducir ruido", "Disminuye el siseo y zumbido detrás de la voz."),
    Triple("enhancevoice", "Mejorar voz", "Hace la voz más clara y cercana."),
    Triple("extract", "Extraer audio", "Separa el sonido del vídeo como un clip aparte."),
)

@Composable
fun HomeScreen(
    shared: List<Uri>,
    consumeShared: () -> Unit,
    open: (path: String, incoming: List<Uri>, then: String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var projects by remember { mutableStateOf<List<ProjectSummary>?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var menuFor by remember { mutableStateOf<ProjectSummary?>(null) }
    var renaming by remember { mutableStateOf<ProjectSummary?>(null) }
    var deleting by remember { mutableStateOf<ProjectSummary?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var licences by remember { mutableStateOf(false) }
    var about by remember { mutableStateOf(false) }
    /** 0 Edit, 1 Projects, 2 Me. */
    var tab by remember { mutableIntStateOf(0) }
    var searching by remember { mutableStateOf(false) }
    /** Projects ticked in Select; null when not selecting. */
    var managing by remember { mutableStateOf<Set<String>?>(null) }
    var deletingMany by remember { mutableStateOf(false) }
    /** The trash: projects deleted in the last thirty days. */
    var trash by remember { mutableStateOf<List<ProjectSummary>?>(null) }
    var showingTrash by remember { mutableStateOf(false) }
    var trashMenu by remember { mutableStateOf<ProjectSummary?>(null) }
    var purging by remember { mutableStateOf<ProjectSummary?>(null) }

    // the Projects tab, however it is reached, takes the mark of the project just edited off
    LaunchedEffect(tab) { if (tab == 1) JustEdited.path = null }

    // a project opened here is the one the Projects tab shows on coming back
    fun edit(path: String, incoming: List<Uri>, then: String?) {
        JustEdited.path = path
        open(path, incoming, then)
    }

    LaunchedEffect(refresh) {
        projects = withContext(Threads.commands) { runCatching { listProjects() }.getOrDefault(emptyList()) }
        trash = withContext(Threads.commands) { runCatching { listTrash() }.getOrDefault(emptyList()) }
    }

    // Light bars over the light pages, light icons over the picture at the top of Edit and over the
    // dark pages; dark again for the editor.
    val activity = LocalContext.current as? ComponentActivity
    val overPicture = tab == 0 && !licences && !about
    val dark = Home.dark
    DisposableEffect(activity, overPicture, dark) {
        activity?.enableEdgeToEdge(
            statusBarStyle = if (overPicture || dark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (dark) {
                SystemBarStyle.dark(android.graphics.Color.BLACK)
            } else {
                SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE)
            },
        )
        onDispose {
            activity?.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
                navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            )
        }
    }

    /** The tool the next picked media is for (a shortcut), or null for a plain new project. */
    var tool by remember { mutableStateOf<String?>(null) }

    fun startProject(uris: List<Uri>, then: String?) {
        if (uris.isEmpty()) return
        scope.launch {
            runCatching {
                withContext(Threads.commands) {
                    val existing = projects ?: runCatching { listProjects() }.getOrDefault(emptyList())
                    createProject(newProjectName(existing), 1080u, 1920u, 30u)
                }
            }.onSuccess { edit(it.path, uris, then) }
                .onFailure { message = it.userMessage }
        }
    }

    // Files shared to the app become a project of their own.
    LaunchedEffect(shared) {
        if (shared.isNotEmpty()) {
            val uris = shared
            consumeShared()
            // shared files open plainly, whatever shortcut was last begun
            startProject(uris, null)
        }
    }

    /** The media picker for a new project; the shortcut belongs to this pick only, a cancelled pick forgets it. */
    fun pick(kinds: io.github.artcraftandroid.capcraft.ui.common.MediaKinds) =
        io.github.artcraftandroid.capcraft.ui.common.MediaPick.open(kinds, multiple = true, onCancel = { tool = null }) { uris ->
            val then = tool
            tool = null
            startProject(uris, then)
        }
    fun newVideo() = pick(io.github.artcraftandroid.capcraft.ui.common.MediaKinds.BOTH)
    fun shortcut(id: String, videoOnly: Boolean) {
        tool = id
        pick(if (videoOnly) io.github.artcraftandroid.capcraft.ui.common.MediaKinds.VIDEO else io.github.artcraftandroid.capcraft.ui.common.MediaKinds.BOTH)
    }

    var audioTools by remember { mutableStateOf(false) }
    var photoTools by remember { mutableStateOf(false) }
    // Shoot and record: the phone's camera records into our cache, and what it records starts a project
    val homeContext = LocalContext.current
    var capture by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { recorded ->
        val uri = capture
        capture = null
        if (recorded && uri != null) startProject(listOf(uri), null)
    }
    fun shoot() {
        val folder = java.io.File(homeContext.cacheDir, "captures").apply { mkdirs() }
        val file = java.io.File(folder, "capture-${System.currentTimeMillis()}.mp4")
        val uri = androidx.core.content.FileProvider.getUriForFile(homeContext, homeContext.packageName + ".files", file)
        capture = uri
        runCatching { camera.launch(uri) }.onFailure {
            capture = null
            message = "No hay una app de cámara para grabar"
        }
    }

    androidx.activity.compose.BackHandler(enabled = tab != 0 || managing != null || searching) {
        when {
            managing != null -> managing = null
            searching -> searching = false
            else -> tab = 0
        }
    }

    Box(Modifier.fillMaxSize().background(Home.Background)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> EditTab(
                        projects = projects.orEmpty(),
                        onNewVideo = ::newVideo,
                        onCaptions = {
                            // Edit photo: a photo of the phone's, opened as the editor's picture
                            tool = "photo"
                            io.github.artcraftandroid.capcraft.ui.common.MediaPick.open(
                                io.github.artcraftandroid.capcraft.ui.common.MediaKinds.IMAGE,
                                multiple = false,
                                onCancel = { tool = null },
                                // the picker's second tab, as the reference's photo editor has it
                                onCollage = { uris ->
                                    tool = null
                                    startProject(uris, "collage")
                                },
                            ) { uris ->
                                tool = null
                                startProject(uris, "photo")
                            }
                        },
                        onShortcut = {
                            when (it.id) {
                                "camera" -> shoot()
                                "audiotools" -> audioTools = true
                                "phototools" -> photoTools = true
                                else -> shortcut(it.id, it.videoOnly)
                            }
                        },
                        onOpen = { edit(it.path, emptyList(), null) },
                        onAllProjects = { tab = 1 },
                        onSearch = { tab = 1; searching = true },
                    )
                    1 -> ProjectsTab(
                        projects = projects,
                        searching = searching,
                        onSearching = { searching = it },
                        managing = managing,
                        onManaging = { managing = it },
                        onOpen = { edit(it.path, emptyList(), null) },
                        onMenu = { menuFor = it },
                        onCreate = ::newVideo,
                        trash = trash,
                        showingTrash = showingTrash,
                        onShowTrash = { showingTrash = it; managing = null },
                        onTrashMenu = { trashMenu = it },
                    )
                    else -> MeTab(
                        projects = projects.orEmpty(),
                        trash = trash.orEmpty(),
                        onOpenTrash = {
                            showingTrash = true
                            managing = null
                            searching = false
                            tab = 1
                        },
                        onTrashEmptied = {
                            refresh++
                            message = it
                        },
                        onLicences = { licences = true },
                        onAbout = { about = true },
                        onCleared = { message = it },
                    )
                }
            }
            val picked = managing
            if (picked != null && tab == 1) {
                SelectBar(
                    all = picked.size == projects.orEmpty().size,
                    count = picked.size,
                    onAll = { managing = if (picked.size == projects.orEmpty().size) emptySet() else projects.orEmpty().map { it.path }.toSet() },
                    onDelete = { deletingMany = true },
                )
            } else {
                BottomBar(tab, latest = projects?.firstOrNull { it.path == JustEdited.path }) {
                    tab = it
                    searching = false
                }
            }
        }

        if (audioTools) {
            ToolsSheet("Herramientas de audio", AUDIO_TOOLS, onClose = { audioTools = false }) { id ->
                audioTools = false
                shortcut(id, videoOnly = true)
            }
        }
        if (photoTools) {
            ToolsSheet("Herramientas de foto", PHOTO_TOOLS, onClose = { photoTools = false }) { id ->
                photoTools = false
                val kinds = when (id) {
                    "collage" -> io.github.artcraftandroid.capcraft.ui.common.MediaKinds.BOTH
                    "lighting" -> io.github.artcraftandroid.capcraft.ui.common.MediaKinds.IMAGE
                    else -> io.github.artcraftandroid.capcraft.ui.common.MediaKinds.VIDEO
                }
                io.github.artcraftandroid.capcraft.ui.common.MediaPick.open(kinds, multiple = id == "collage", onCancel = {}) { uris ->
                    startProject(uris.take(9), id)
                }
            }
        }

        if (deletingMany) {
            val picked = managing.orEmpty()
            HomeConfirm(
                text = "¿Mover ${picked.size} proyecto${if (picked.size == 1) "" else "s"} a la papelera? Se guardarán durante 30 días.",
                confirm = "Mover",
                onDismiss = { deletingMany = false },
            ) {
                deletingMany = false
                managing = null
                scope.launch {
                    withContext(Threads.commands) { picked.forEach { runCatching { trashProject(it) } } }
                    message = "Movido a la papelera"
                    refresh++
                }
            }
        }
        menuFor?.let { p ->
            ProjectSheet(
                p,
                onDismiss = { menuFor = null },
                onRename = { menuFor = null; renaming = p },
                onDuplicate = {
                    menuFor = null
                    scope.launch {
                        runCatching { withContext(Threads.commands) { duplicateProject(p.path, p.name) } }
                            .onFailure { message = it.userMessage }
                        refresh++
                    }
                },
                onDelete = { menuFor = null; deleting = p },
            )
        }
        renaming?.let { p ->
            RenameSheet(p.name, onDismiss = { renaming = null }) { name ->
                renaming = null
                scope.launch {
                    runCatching { withContext(Threads.commands) { renameProject(p.path, name) } }
                        .onFailure { message = it.userMessage }
                    refresh++
                }
            }
        }
        deleting?.let { p ->
            HomeConfirm(
                text = "¿Mover este proyecto a la papelera? Se guardará durante 30 días.",
                confirm = "Mover",
                onDismiss = { deleting = null },
            ) {
                deleting = null
                scope.launch {
                    runCatching { withContext(Threads.commands) { trashProject(p.path) } }
                        .onSuccess { message = "Movido a la papelera" }
                        .onFailure { message = it.userMessage }
                    refresh++
                }
            }
        }
        trashMenu?.let { p ->
            TrashSheet(
                p,
                onDismiss = { trashMenu = null },
                onRestore = {
                    trashMenu = null
                    scope.launch {
                        runCatching { withContext(Threads.commands) { restoreProject(p.path) } }
                            .onSuccess { message = "Restaurado" }
                            .onFailure { message = it.userMessage }
                        refresh++
                    }
                },
                onDelete = { trashMenu = null; purging = p },
            )
        }
        purging?.let { p ->
            HomeConfirm(
                text = "¿Eliminar este proyecto definitivamente? Esta acción no se puede deshacer.",
                confirm = "Eliminar",
                onDismiss = { purging = null },
            ) {
                purging = null
                scope.launch {
                    runCatching { withContext(Threads.commands) { deleteProject(p.path) } }
                        .onFailure { message = it.userMessage }
                    refresh++
                }
            }
        }
        if (about) AboutScreen(onBack = { about = false })
        if (licences) LicencesScreen(onBack = { licences = false })
        Toast(message) { message = null }
    }
}

// ── Edit ──

@Composable
private fun EditTab(
    projects: List<ProjectSummary>,
    onNewVideo: () -> Unit,
    onCaptions: () -> Unit,
    onShortcut: (Shortcut) -> Unit,
    onOpen: (ProjectSummary) -> Unit,
    onAllProjects: () -> Unit,
    onSearch: () -> Unit,
) {
    val festiveTransition = rememberInfiniteTransition(label = "nexcut_festive")
    val snowPhase by festiveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 14_000, easing = LinearEasing), RepeatMode.Restart),
        label = "snow",
    )
    val twinklePhase by festiveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 3_600, easing = LinearEasing), RepeatMode.Restart),
        label = "twinkle",
    )

    Column(Modifier.fillMaxSize().background(Home.Background).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth()) {
            HeroArt(
                snowPhase = snowPhase,
                twinklePhase = twinklePhase,
                modifier = Modifier.matchParentSize(),
            )
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                // Header bar with NexCut wordmark, subtle Santa hat, and search button
                Row(
                    Modifier.fillMaxWidth().height(50.dp).padding(start = 16.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        Text(
                            "NexCut",
                            style = ink(22f, FontWeight.ExtraBold, Color.White).copy(
                                letterSpacing = (-0.5).sp,
                                shadow = androidx.compose.ui.graphics.Shadow(
                                    color = Color(0x66000000),
                                    offset = Offset(0f, 1.5f),
                                    blurRadius = 8f,
                                ),
                            ),
                            modifier = Modifier.padding(top = 6.dp, end = 10.dp),
                        )
                        SantaHatMark(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp, 18.dp),
                            tilt = 22f,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(Color.White.copy(alpha = 0.09f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.16f), androidx.compose.foundation.shape.CircleShape)
                            .clickable(onClick = onSearch),
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph(LucideIcons.Search, Color.White, size = 19.dp, description = "Buscar proyectos")
                    }
                }

                Spacer(Modifier.height(118.dp))

                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onNewVideo)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SparkleStar(
                        color = Color(0xFFFFD97D),
                        pulse = 0.65f + 0.35f * kotlin.math.sin(twinklePhase),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Crea tu próximo vídeo",
                        style = ink(20f, FontWeight.Bold, Color.White).copy(letterSpacing = (-0.2).sp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph(LucideIcons.ChevronRight, Color.White, size = 13.dp)
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Primary action cards: New video (accented + mini Santa hat) and Edit photo (glass + bauble)
                Row(
                    Modifier.fillMaxWidth().height(98.dp).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CreateCard(
                        label = "Nuevo vídeo",
                        subtitle = "Clips, audio y texto",
                        accent = true,
                        modifier = Modifier.weight(1.55f),
                        onClick = onNewVideo,
                        ornament = {
                            SantaHatMark(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(22.dp, 17.dp),
                                tilt = 16f,
                            )
                        },
                    ) {
                        Glyph(LucideIcons.Plus, Palette.OnAccent, size = 19.dp)
                    }
                    CreateCard(
                        label = "Editar foto",
                        subtitle = "Ajustes y collage",
                        accent = false,
                        modifier = Modifier.weight(1f),
                        onClick = onCaptions,
                        ornament = {
                            BaubleMark(
                                color = Color(0xFFE63946),
                                twinkle = 0.65f + 0.35f * kotlin.math.cos(twinklePhase),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 10.dp)
                                    .size(16.dp, 24.dp),
                            )
                        },
                    ) {
                        Glyph(LucideIcons.Image, Palette.Black, size = 17.dp)
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        if (projects.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Recientes", style = ink(14f, FontWeight.SemiBold, Color.White))
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color(0xFFFFD166).copy(alpha = 0.65f + 0.35f * kotlin.math.sin(twinklePhase * 1.4f))),
                )
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAllProjects)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Ver todos", style = ink(12.5f, FontWeight.Medium, Home.Muted))
                    Spacer(Modifier.width(2.dp))
                    Glyph(LucideIcons.ChevronRight, Home.Muted, size = 14.dp)
                }
            }
            Box(Modifier.fillMaxWidth()) {
                LazyRow(
                    contentPadding = PaddingValues(start = 16.dp, end = 64.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    items(projects.take(12), key = { it.path }) { p -> StripTile(p) { onOpen(p) } }
                }
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(56.dp)
                        .height(94.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Home.Background.copy(alpha = 0f), Home.Background.copy(alpha = 0.9f)),
                            ),
                        ),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        Modifier
                            .padding(end = 12.dp)
                            .size(34.dp, 54.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF1A1D22))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(9.dp))
                            .clickable(onClick = onAllProjects),
                        contentAlignment = Alignment.Center,
                    ) { Glyph(LucideIcons.ChevronRight, Color.White, size = 19.dp, description = "Todos los proyectos") }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Tools grid with crisp section header, balanced dark tiles, uniform spacing and alignment
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Herramientas", style = ink(14f, FontWeight.SemiBold, Color.White))
            Spacer(Modifier.width(6.dp))
            SparkleStar(
                color = Palette.Accent,
                pulse = 0.55f + 0.45f * kotlin.math.cos(twinklePhase * 0.9f),
                modifier = Modifier.size(11.dp),
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SHORTCUTS.chunked(3).forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { s ->
                        Column(
                            Modifier
                                .weight(1f)
                                .height(78.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF111216))
                                .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .clickable { onShortcut(s) }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1B1E24)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Glyph(s.icon, Color.White.copy(alpha = 0.94f), size = 19.dp)
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                s.label,
                                style = ink(12f, FontWeight.Medium, Color(0xFFE5E7EB)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

/**
 * Audio tools: a frosted page over Home, its tools listed at the foot with a line each, and a round
 * button to close it, as the reference shows its own.
 */
@Composable
private fun ToolsSheet(title: String, tools: List<Triple<String, String, String>>, onClose: () -> Unit, onTool: (String) -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(Home.Wash))
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
    ) {
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            Text(title, style = ink(22f, FontWeight.Bold))
            Spacer(Modifier.height(18.dp))
            tools.forEach { (id, name, line) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onTool(id) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Home.Round), contentAlignment = Alignment.Center) {
                        Glyph(
                            when (id) {
                                "record" -> LucideIcons.Mic
                                "noise" -> LucideIcons.AudioWaveform
                                "enhancevoice" -> LucideIcons.MicVocal
                                "collage" -> LucideIcons.LayoutTemplate
                                "lighting" -> LucideIcons.Lightbulb
                                "framecapture" -> LucideIcons.ImagePlay
                                else -> LucideIcons.AudioLines
                            },
                            Home.Ink,
                            size = 22.dp,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(name, style = ink(16f, FontWeight.Medium))
                        Text(line, style = ink(13f, color = Home.Muted))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Home.Round).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Glyph(LucideIcons.X, Home.Ink, size = 20.dp, description = "Cerrar") }
        }
    }
}

/**
 * Header artwork: a sleek dark winter backdrop blending into pure black, with tilted film frames,
 * gently twinkling garland lights, a layered decorative Christmas tree with gifts, stars, and
 * slowly falling snow.
 */
@Composable
private fun HeroArt(
    snowPhase: Float,
    twinklePhase: Float,
    modifier: Modifier,
) {
    val page = Home.Background
    Canvas(modifier) {
        val w = size.width
        val h = size.height

        // Deep winter obsidian sky with subtle evergreen, ruby and cyan depth
        drawRect(
            Brush.verticalGradient(
                listOf(
                    Color(0xFF0A1D29),
                    Color(0xFF102832),
                    Color(0xFF1B121D),
                    Color(0xFF070709),
                    page,
                ),
                startY = 0f,
                endY = h,
            ),
        )
        // Soft festive ambient glows
        drawCircle(
            Brush.radialGradient(listOf(Color(0x3EFFD27D), Color.Transparent), Offset(w * 0.84f, h * 0.22f), w * 0.44f),
            w * 0.44f,
            Offset(w * 0.84f, h * 0.22f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x33D62839), Color.Transparent), Offset(w * 0.14f, h * 0.36f), w * 0.40f),
            w * 0.40f,
            Offset(w * 0.14f, h * 0.36f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x2800CAE0), Color.Transparent), Offset(w * 0.56f, h * 0.26f), w * 0.42f),
            w * 0.42f,
            Offset(w * 0.56f, h * 0.26f),
        )

        // Subtle tilted timeline frames (NEXCUT visual signature)
        rotate(-14f, Offset(w * 0.55f, h * 0.32f)) {
            val fw = w * 0.19f
            val fh = fw * 0.6f
            for (row in 0 until 2) {
                for (i in -1 until 6) {
                    val x = i * (fw + w * 0.025f) + row * fw * 0.5f
                    val y = h * 0.20f + row * (fh + w * 0.03f)
                    drawRoundRect(
                        Color.White.copy(alpha = if ((i + row) % 3 == 0) 0.10f else 0.045f),
                        Offset(x, y),
                        Size(fw, fh),
                        CornerRadius(fw * 0.09f),
                    )
                }
            }
        }

        // Elegant draped evergreen garland line + softly twinkling warm/ruby/cyan lights
        val wireY0 = h * 0.145f
        val sagMax = h * 0.075f
        val wirePath = Path().apply {
            moveTo(0f, wireY0)
            val steps = 28
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val sx = w * t
                val sy = wireY0 + kotlin.math.sin(t * Math.PI).toFloat() * sagMax
                lineTo(sx, sy)
            }
        }
        drawPath(wirePath, Color(0xFF1A4331).copy(alpha = 0.72f), style = Stroke(width = 7f, cap = StrokeCap.Round))
        drawPath(wirePath, Color.White.copy(alpha = 0.20f), style = Stroke(width = 1.6f))

        val bulbColors = listOf(
            Color(0xFFFFD166),
            Color(0xFFFF595E),
            Color(0xFF00CAE0),
            Color(0xFFFFF3C4),
        )
        val bulbCount = 11
        for (i in 1 until bulbCount) {
            val t = i.toFloat() / bulbCount
            val bx = w * t
            val by = wireY0 + kotlin.math.sin(t * Math.PI).toFloat() * sagMax
            val pulse = 0.52f + 0.48f * kotlin.math.sin(twinklePhase + i * 1.15f)
            val c = bulbColors[i % bulbColors.size]
            // Dark lamp socket
            drawRoundRect(Color(0xFF20242A), Offset(bx - 2.5f, by - 1f), Size(5f, 5f), CornerRadius(1.5f))
            // Soft outer halo
            drawCircle(
                Brush.radialGradient(
                    listOf(c.copy(alpha = 0.55f * pulse), Color.Transparent),
                    Offset(bx, by + 6.5f),
                    19f + 4f * pulse,
                ),
                19f + 4f * pulse,
                Offset(bx, by + 6.5f),
            )
            // Bulb glass core
            drawCircle(c.copy(alpha = 0.65f + 0.35f * pulse), 4.2f, Offset(bx, by + 6.5f))
            drawCircle(Color.White.copy(alpha = 0.65f * pulse), 1.6f, Offset(bx - 1f, by + 5.3f))
        }

        // Decorative layered Christmas tree on the right above the create cards
        val treeX = w * 0.80f
        val treeBaseY = h * 0.61f
        val pineBright = Color(0xFF267D5C)
        val pineMid = Color(0xFF1A5E45)
        val pineDeep = Color(0xFF103F2E)
        // Soft aura behind tree
        drawCircle(
            Brush.radialGradient(listOf(Color(0x28FFD166), Color.Transparent), Offset(treeX, treeBaseY - h * 0.22f), w * 0.20f),
            w * 0.20f,
            Offset(treeX, treeBaseY - h * 0.22f),
        )
        // Trunk
        val trunkW = w * 0.028f
        val trunkH = h * 0.052f
        drawRoundRect(
            Color(0xFF5A3929),
            Offset(treeX - trunkW / 2f, treeBaseY - trunkH),
            Size(trunkW, trunkH + 4f),
            CornerRadius(3f),
        )
        // Multi-tier pine triangles with subtle snow highlights on branch tips
        val tiers = listOf(
            Triple(0.115f, 0.165f, 0.042f) to pineDeep,
            Triple(0.095f, 0.245f, 0.125f) to pineMid,
            Triple(0.072f, 0.320f, 0.205f) to pineBright,
            Triple(0.048f, 0.382f, 0.278f) to Color(0xFF2E906B),
        )
        tiers.forEach { (geom, col) ->
            val (halfW, topOff, botOff) = geom
            val topY = treeBaseY - h * topOff
            val botY = treeBaseY - h * botOff
            val path = Path().apply {
                moveTo(treeX, topY)
                lineTo(treeX - w * halfW, botY)
                quadraticTo(treeX, botY + h * 0.015f, treeX + w * halfW, botY)
                close()
            }
            drawPath(path, col.copy(alpha = 0.94f))
            // Subtle snow rim on each tier edge
            drawLine(
                Color.White.copy(alpha = 0.34f),
                Offset(treeX - w * halfW + 4f, botY),
                Offset(treeX - w * halfW * 0.45f, botY + h * 0.006f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round,
            )
            drawLine(
                Color.White.copy(alpha = 0.28f),
                Offset(treeX + w * halfW * 0.48f, botY + h * 0.006f),
                Offset(treeX + w * halfW - 4f, botY),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round,
            )
        }
        // Subtle diagonal garland ribbon across the tree
        drawLine(
            Color(0xFFFFE599).copy(alpha = 0.48f),
            Offset(treeX - w * 0.036f, treeBaseY - h * 0.285f),
            Offset(treeX + w * 0.056f, treeBaseY - h * 0.225f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round,
        )
        drawLine(
            Color(0xFFFFE599).copy(alpha = 0.44f),
            Offset(treeX - w * 0.068f, treeBaseY - h * 0.165f),
            Offset(treeX + w * 0.082f, treeBaseY - h * 0.095f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round,
        )
        // Twinkling ornaments on the tree
        listOf(
            Triple(-0.045f, 0.085f, Color(0xFFFF595E)),
            Triple(0.052f, 0.092f, Color(0xFFFFD166)),
            Triple(0.005f, 0.115f, Color(0xFF00CAE0)),
            Triple(-0.025f, 0.165f, Color(0xFFFFE599)),
            Triple(0.035f, 0.178f, Color(0xFFFF595E)),
            Triple(-0.008f, 0.238f, Color(0xFF9BF6FF)),
            Triple(0.024f, 0.258f, Color(0xFFFFD166)),
            Triple(-0.014f, 0.305f, Color(0xFFFF595E)),
        ).forEachIndexed { idx, (dx, dy, c) ->
            val op = 0.58f + 0.42f * kotlin.math.sin(twinklePhase * 1.3f + idx * 0.9f)
            val ox = treeX + w * dx
            val oy = treeBaseY - h * dy
            drawCircle(c.copy(alpha = 0.36f * op), 7.5f, Offset(ox, oy))
            drawCircle(c.copy(alpha = 0.72f + 0.28f * op), 3.4f, Offset(ox, oy))
        }
        // Glowing golden star topper
        val starY = treeBaseY - h * 0.395f
        val starPulse = 0.70f + 0.30f * kotlin.math.sin(twinklePhase * 1.1f)
        drawCircle(
            Brush.radialGradient(listOf(Color(0x88FFD97D), Color.Transparent), Offset(treeX, starY), 18f * starPulse),
            18f * starPulse,
            Offset(treeX, starY),
        )
        drawFourPointStar(treeX, starY, 10.5f, Color(0xFFFFE7A3).copy(alpha = 0.98f))
        // Two small gift boxes tucked beside the trunk
        val giftY = treeBaseY - h * 0.036f
        drawRoundRect(Color(0xFFC1121F), Offset(treeX - w * 0.088f, giftY), Size(w * 0.050f, h * 0.038f), CornerRadius(3f))
        drawRect(Color(0xFFFFD166), Offset(treeX - w * 0.066f, giftY), Size(3.5f, h * 0.038f))
        drawRect(Color(0xFFFFD166), Offset(treeX - w * 0.088f, giftY + h * 0.016f), Size(w * 0.050f, 3.2f))
        drawRoundRect(Color(0xFF00778A), Offset(treeX + w * 0.034f, giftY + 4f), Size(w * 0.044f, h * 0.031f), CornerRadius(3f))
        drawRect(Color(0xFFFFFFFF).copy(alpha = 0.85f), Offset(treeX + w * 0.053f, giftY + 4f), Size(3f, h * 0.031f))

        // Crisp decorative snowflakes and twinkling stars
        val starPositions = listOf(
            Triple(0.11f, 0.25f, 5.5f),
            Triple(0.34f, 0.14f, 4.5f),
            Triple(0.56f, 0.23f, 6f),
            Triple(0.68f, 0.36f, 4.5f),
            Triple(0.24f, 0.43f, 5f),
            Triple(0.92f, 0.28f, 4.5f),
        )
        starPositions.forEachIndexed { idx, (sx, sy, r) ->
            val alpha = 0.30f + 0.55f * (0.5f + 0.5f * kotlin.math.sin(twinklePhase + idx * 1.35f))
            drawFourPointStar(w * sx, h * sy, r, Color(0xFFFFF8E1).copy(alpha = alpha))
        }

        // Slowly falling snow particles (deterministic, zero per-frame allocations)
        for (i in 0 until 26) {
            val seedX = ((i * 37 + 13) % 100) / 100f
            val seedY = ((i * 53 + 7) % 100) / 100f
            val speed = 1f + (i % 3) * 0.5f
            val fy = (seedY + snowPhase * speed) % 1f
            val sway = kotlin.math.sin((fy * 2f * Math.PI + i * 0.8).toDouble()).toFloat() * (w * 0.018f)
            val fx = (w * seedX + sway + w) % w
            val r = 1.6f + (i % 4) * 0.85f
            val fade = (1f - (fy - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
            val alpha = (0.28f + (i % 3) * 0.18f) * fade
            if (i % 7 == 0) {
                // Crisp geometric snowflake drifting down
                val col = Color.White.copy(alpha = alpha * 0.95f)
                val sr = r * 2.2f
                for (k in 0 until 3) {
                    val angle = k * Math.PI / 3.0 + snowPhase * 0.6
                    val dx = (kotlin.math.cos(angle) * sr).toFloat()
                    val dy = (kotlin.math.sin(angle) * sr).toFloat()
                    drawLine(col, Offset(fx - dx, h * fy - dy), Offset(fx + dx, h * fy + dy), strokeWidth = 1.2f, cap = StrokeCap.Round)
                }
            } else {
                drawCircle(Color.White.copy(alpha = alpha), r, Offset(fx, h * fy))
            }
        }

        // Smooth seamless blend into pure black page background
        drawRect(
            Brush.verticalGradient(
                listOf(page.copy(alpha = 0f), page.copy(alpha = 0.78f), page),
                startY = h * 0.62f,
                endY = h,
            ),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
) {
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
    drawPath(path, color)
}

/** Small four-point decorative sparkle icon. */
@Composable
private fun SparkleStar(color: Color, pulse: Float, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        drawFourPointStar(size.width / 2f, size.height / 2f, r, color.copy(alpha = pulse.coerceIn(0.25f, 1f)))
    }
}

/** Compact vector Santa hat ornament placed gently on corners of NexCut elements. */
@Composable
private fun SantaHatMark(modifier: Modifier, tilt: Float = 18f) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        rotate(tilt, Offset(w * 0.45f, h * 0.65f)) {
            val cone = Path().apply {
                moveTo(w * 0.14f, h * 0.72f)
                quadraticTo(w * 0.28f, h * 0.08f, w * 0.76f, h * 0.24f)
                quadraticTo(w * 0.66f, h * 0.46f, w * 0.72f, h * 0.72f)
                close()
            }
            drawPath(cone, Color(0xFFD92638))
            // Soft highlight along the crown
            val sheen = Path().apply {
                moveTo(w * 0.25f, h * 0.60f)
                quadraticTo(w * 0.34f, h * 0.20f, w * 0.64f, h * 0.28f)
            }
            drawPath(sheen, Color(0xFFFF7582).copy(alpha = 0.45f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
            // White fur brim
            drawRoundRect(
                Color(0xFFF9FAFB),
                Offset(w * 0.06f, h * 0.65f),
                Size(w * 0.74f, h * 0.28f),
                CornerRadius(h * 0.14f),
            )
            // Fluffy pom-pom
            drawCircle(Color(0xFFF9FAFB), h * 0.17f, Offset(w * 0.84f, h * 0.32f))
        }
    }
}

/** Minimal hanging ornament bauble for festive detail. */
@Composable
private fun BaubleMark(color: Color, twinkle: Float, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val r = (w * 0.40f).coerceAtMost(h * 0.26f)
        val cy = h - r - 1f
        // Hanging string
        drawLine(Color(0xFFFFE599).copy(alpha = 0.65f), Offset(cx, 0f), Offset(cx, cy - r - 1f), strokeWidth = 1.2f)
        // Cap
        drawRoundRect(Color(0xFFFFD166), Offset(cx - r * 0.38f, cy - r - 2.6f), Size(r * 0.76f, 3.2f), CornerRadius(1f))
        // Glow + bauble sphere
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.40f * twinkle), Color.Transparent), Offset(cx, cy), r * 1.9f),
            r * 1.9f,
            Offset(cx, cy),
        )
        drawCircle(color, r, Offset(cx, cy))
        // Gloss highlight
        drawCircle(Color.White.copy(alpha = 0.55f), r * 0.28f, Offset(cx - r * 0.32f, cy - r * 0.30f))
    }
}

/** A create card over the hero backdrop with refined glass/accent styling and optional corner ornament. */
@Composable
private fun CreateCard(
    label: String,
    subtitle: String,
    accent: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    ornament: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {},
    glyph: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(15.dp)
    val bg = if (accent) {
        Brush.linearGradient(listOf(Color(0xE6102A33), Color(0xEB0E161C)))
    } else {
        Brush.linearGradient(listOf(Color(0xDC1B1D23), Color(0xE6121318)))
    }
    val strokeColor = if (accent) Palette.Accent.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.14f)
    Box(
        modifier
            .fillMaxSize()
            .clip(shape)
            .background(bg)
            .border(1.dp, strokeColor, shape)
            .clickable(onClick = onClick),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (accent) Palette.Accent else Color.White),
                contentAlignment = Alignment.Center,
            ) { glyph() }
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                style = ink(14.5f, FontWeight.SemiBold, Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                subtitle,
                style = ink(10.5f, FontWeight.Normal, if (accent) Palette.Accent.copy(alpha = 0.85f) else Home.Muted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ornament()
    }
}

/** A recent project thumbnail tile in the horizontal strip with crisp border, type chip and duration. */
@Composable
private fun StripTile(p: ProjectSummary, onClick: () -> Unit) {
    val cover = rememberCover(p)
    val photo = isPhoto(p)
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(82.dp, 94.dp)
            .clip(shape)
            .background(Color(0xFF14161B))
            .border(0.75.dp, Color.White.copy(alpha = 0.11f), shape)
            .clickable(onClick = onClick),
    ) {
        if (cover != null) {
            Image(
                cover.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Glyph(if (photo) LucideIcons.Image else LucideIcons.Film, Home.Muted, size = 22.dp)
            }
        }
        // Subtle top-left media type badge
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(5.dp)
                .size(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0x99000000)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(if (photo) LucideIcons.Image else LucideIcons.Scissors, Color.White, size = 11.dp)
        }
        // Smooth bottom gradient scrim for legible title and duration
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000)))),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 6.dp, vertical = 5.dp)) {
            Text(
                p.name.ifBlank { "Sin título" },
                style = ink(10.5f, FontWeight.SemiBold, Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!photo && p.durationUs > 0L) {
                Text(
                    clock(p.durationUs),
                    style = ink(9.5f, FontWeight.Normal, Color.White.copy(alpha = 0.78f)),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun rememberCover(p: ProjectSummary): android.graphics.Bitmap? {
    val cover by produceState<android.graphics.Bitmap?>(null, p.cover, p.modifiedMs) {
        value = p.cover?.let { path ->
            withContext(Threads.thumbnails) {
                runCatching { BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = 2 }) }.getOrNull()
            }
        }
    }
    return cover
}

// ── Projects ──

@Composable
private fun ProjectsTab(
    projects: List<ProjectSummary>?,
    searching: Boolean,
    onSearching: (Boolean) -> Unit,
    managing: Set<String>?,
    onManaging: (Set<String>?) -> Unit,
    onOpen: (ProjectSummary) -> Unit,
    onMenu: (ProjectSummary) -> Unit,
    onCreate: () -> Unit,
    trash: List<ProjectSummary>?,
    showingTrash: Boolean,
    onShowTrash: (Boolean) -> Unit,
    onTrashMenu: (ProjectSummary) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    // All, Video and Photo, as the reference's chips sort its projects
    var kind by remember { mutableIntStateOf(0) }
    val shown = projects?.let { list ->
        val sorted = when (kind) {
            1 -> list.filter { !isPhoto(it) }
            2 -> list.filter { isPhoto(it) }
            else -> list
        }
        if (searching && query.isNotBlank()) sorted.filter { it.name.contains(query.trim(), ignoreCase = true) } else sorted
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (searching) {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                    Row(
                        Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(8.dp)).background(Home.Tile).padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(LucideIcons.Search, Home.Muted, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text("Buscar proyectos", style = ink(15f, color = Home.Muted))
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = ink(15f),
                                cursorBrush = SolidColor(Palette.Accent),
                                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                            )
                        }
                    }
                    Text(
                        "Cancelar",
                        style = ink(15f),
                        modifier = Modifier.clickable { query = ""; onSearching(false) }.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                } else {
                    Text("Proyectos", style = ink(22f, FontWeight.Bold), modifier = Modifier.weight(1f))
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { onSearching(true) }, contentAlignment = Alignment.Center) {
                        Glyph(LucideIcons.Search, Home.Ink, size = 24.dp, description = "Buscar proyectos")
                    }
                }
            }
            // the shelves along the top, as the reference has its Local and Trash
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                listOf("Local" to false, "Papelera" to true).forEach { (label, isTrash) ->
                    val on = showingTrash == isTrash
                    Column(
                        Modifier.clickable { onShowTrash(isTrash) }.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(label, style = ink(15f, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) Home.Ink else Home.Muted))
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.size(28.dp, 2.dp).background(if (on) Home.Ink else Color.Transparent))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Home.Hairline))
            if (showingTrash) {
                Text(
                    "Los proyectos aquí se eliminan definitivamente tras 30 días.",
                    style = ink(13f, color = Home.Muted),
                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp),
                )
                val bin = trash
                when {
                    bin == null -> Unit
                    bin.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 96.dp), contentAlignment = Alignment.Center) {
                        Text("La papelera está vacía", style = ink(14f, color = Home.Muted))
                    }
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(bin, key = { it.path }) { p -> ProjectRow(p, ticked = null, onOpen = { onTrashMenu(p) }, onMenu = { onTrashMenu(p) }) }
                    }
                }
                return@Column
            }
            if (!projects.isNullOrEmpty()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Todos", "Vídeo", "Foto").forEachIndexed { i, name ->
                        Box(
                            Modifier.height(34.dp).clip(RoundedCornerShape(8.dp))
                                .border(if (i == kind) 1.5.dp else 1.dp, if (i == kind) Home.Ink else Home.Hairline, RoundedCornerShape(8.dp))
                                .clickable { kind = i }.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(name, style = ink(14f, if (i == kind) FontWeight.Medium else FontWeight.Normal)) }
                    }
                }
                val count = shown?.size ?: projects.size
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$count proyecto${if (count == 1) "" else "s"}", style = ink(16f, FontWeight.Medium), modifier = Modifier.weight(1f))
                    Text(
                        if (managing == null) "Seleccionar" else "Listo",
                        style = ink(15f, color = Home.Muted),
                        modifier = Modifier.clickable { onManaging(if (managing == null) emptySet() else null) }.padding(8.dp),
                    )
                }
            }
            when {
                shown == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Palette.Accent, modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                }
                shown.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 96.dp), contentAlignment = Alignment.Center) {
                    Text(if (searching && query.isNotBlank()) "No se encontraron proyectos" else "Aún no hay proyectos", style = ink(14f, color = Home.Muted))
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(shown, key = { it.path }) { p ->
                        ProjectRow(
                            p,
                            ticked = managing?.contains(p.path),
                            onOpen = {
                                val m = managing
                                if (m != null) onManaging(if (p.path in m) m - p.path else m + p.path) else onOpen(p)
                            },
                            onMenu = { onMenu(p) },
                        )
                    }
                }
            }
        }
        if (managing == null && !showingTrash) {
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Palette.Accent)
                    .clickable(onClick = onCreate)
                    .padding(start = 14.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    Glyph(LucideIcons.Plus, Palette.Accent, size = 16.dp)
                }
                Spacer(Modifier.width(8.dp))
                Text("Crear", style = ink(17f, FontWeight.Medium, Color.White))
            }
        }
    }
}

/** Whether [p] was made as a photo (Edit photo, Smart lighting, a collage of photos). */
private fun isPhoto(p: ProjectSummary) = java.io.File(p.path, io.github.artcraftandroid.capcraft.ui.editor.PHOTO_MARK).exists()

@Composable
private fun ProjectRow(p: ProjectSummary, ticked: Boolean?, onOpen: () -> Unit, onMenu: () -> Unit) {
    val cover = rememberCover(p)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(74.dp).clip(RoundedCornerShape(6.dp)).background(Home.Tile), contentAlignment = Alignment.Center) {
            if (cover != null) {
                Image(cover.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Glyph(LucideIcons.Film, Home.Muted, size = 24.dp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name.ifBlank { "Sin título" }, style = ink(15f, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(stamp(p.modifiedMs), style = ink(13f, color = Home.Muted))
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // a photo project shows a picture and its size alone, as the reference lists them
                val photo = isPhoto(p)
                Glyph(if (photo) LucideIcons.Image else LucideIcons.Scissors, Home.Muted, size = 12.dp)
                Spacer(Modifier.width(4.dp))
                Text(size(p.sizeBytes), style = ink(13f, color = Home.Muted))
                if (!photo) {
                    Box(Modifier.padding(horizontal = 6.dp).size(1.dp, 10.dp).background(Home.Ring))
                    Text(clock(p.durationUs), style = ink(13f, color = Home.Muted))
                }
            }
        }
        if (ticked == null) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onMenu), contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.Ellipsis, Home.Muted, size = 20.dp, description = "Más")
            }
        } else {
            Box(
                Modifier.size(24.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (ticked) Palette.Accent else Color.Transparent)
                    .then(if (ticked) Modifier else Modifier.border(1.5.dp, Home.Ring, RoundedCornerShape(12.dp))),
                contentAlignment = Alignment.Center,
            ) {
                if (ticked) Glyph(LucideIcons.Check, Color.White, size = 16.dp)
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}

/** When a project was last changed, in the phone's own order of day, month and year. */
private fun stamp(ms: Long): String {
    val pattern = android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "MMddyyyyHHmm").replace(", ", " ")
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ms))
}

private fun size(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.0fGB".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.0fMB".format(bytes / (1L shl 20).toDouble())
    else -> "%.0fKB".format(bytes / 1024.0)
}

/** In Select, in place of the tab bar: all or none, and delete the ticked. */
@Composable
private fun SelectBar(all: Boolean, count: Int, onAll: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Home.Background).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Home.Hairline))
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (all) "Deseleccionar todo" else "Seleccionar todo", style = ink(15f), modifier = Modifier.clickable(onClick = onAll).padding(8.dp))
            Spacer(Modifier.weight(1f))
            Text(
                "Eliminar ($count)",
                style = ink(15f, FontWeight.SemiBold, if (count == 0) Home.Muted else Palette.Danger),
                modifier = Modifier.clickable(enabled = count > 0, onClick = onDelete).padding(8.dp),
            )
        }
    }
}

/** The project last opened in the editor this run, until the Projects tab is opened. */
private object JustEdited {
    var path by mutableStateOf<String?>(null)
}

/**
 * Refined dark bottom navigation bar with active cyan capsule indicator and subtle festive
 * pin-light accents along the top hairline.
 */
@Composable
private fun BottomBar(tab: Int, latest: ProjectSummary?, onTab: (Int) -> Unit) {
    val cover = latest?.let { rememberCover(it) }
    val pulseTransition = rememberInfiniteTransition(label = "bar_lights")
    val barPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 4_200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar_twinkle",
    )
    Column(Modifier.fillMaxWidth().background(Color(0xFF090A0D)).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(2.dp)) {
            Box(Modifier.fillMaxWidth().height(1.dp).align(Alignment.Center).background(Color.White.copy(alpha = 0.09f)))
            Canvas(Modifier.fillMaxSize()) {
                val dotColors = listOf(Color(0xFFFFD166), Color(0xFFFF595E), Color(0xFF00CAE0))
                val count = 9
                for (i in 1 until count) {
                    val x = size.width * (i.toFloat() / count)
                    val a = 0.20f + 0.55f * (0.5f + 0.5f * kotlin.math.sin(barPhase + i * 0.9f))
                    drawCircle(dotColors[i % dotColors.size].copy(alpha = a), 2.1f, Offset(x, size.height / 2f))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                Triple("Editar", LucideIcons.Scissors, 0),
                Triple("Proyectos", LucideIcons.Folder, 1),
                Triple("Ajustes", LucideIcons.Settings2, 2),
            ).forEach { (label, icon, i) ->
                val on = tab == i
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTab(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .width(48.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (on) Palette.Accent.copy(alpha = 0.16f) else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            i == 1 && on -> Glyph(MaterialIcons.FolderFill, Palette.Accent, size = 21.dp)
                            i == 0 && on -> Glyph(MaterialIcons.ContentCut, Palette.Accent, size = 20.dp)
                            i == 1 && cover != null -> Image(
                                cover.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(21.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(0.75.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
                            )
                            else -> Glyph(icon, if (on) Palette.Accent else Color(0xFF8C8F98), size = 20.dp)
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        style = ink(
                            11f,
                            if (on) FontWeight.SemiBold else FontWeight.Normal,
                            if (on) Palette.Accent else Color(0xFF8C8F98),
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// ── Ajustes ──

/** Real local settings, storage tools, and app information for NexCut. */
@Composable
private fun MeTab(
    projects: List<ProjectSummary>,
    trash: List<ProjectSummary>,
    onOpenTrash: () -> Unit,
    onTrashEmptied: (String) -> Unit,
    onLicences: () -> Unit,
    onAbout: () -> Unit,
    onCleared: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version = remember { appVersion(context) }
    val prefs = remember { context.getSharedPreferences("capcraft-settings", android.content.Context.MODE_PRIVATE) }
    var linkageOn by remember { mutableStateOf(prefs.getBoolean("linkage", true)) }
    var cache by remember { mutableStateOf<Long?>(null) }
    var clearing by remember { mutableStateOf(false) }
    var emptyingTrash by remember { mutableStateOf(false) }
    val projectsBytes = remember(projects) { projects.sumOf { it.sizeBytes } }
    val trashBytes = remember(trash) { trash.sumOf { it.sizeBytes } }
    LaunchedEffect(Unit) { cache = withContext(Threads.commands) { cacheSize(context) } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Ajustes", style = ink(22f, FontWeight.Bold))
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            // Compact storage summary card with real local project/trash/cache data
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Home.Tile)
                    .padding(vertical = 14.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                SummaryStat("${projects.size}", "Proyectos\n${size(projectsBytes)}")
                Box(Modifier.size(1.dp, 34.dp).background(Home.Hairline).align(Alignment.CenterVertically))
                SummaryStat("${trash.size}", "Papelera\n${size(trashBytes)}")
                Box(Modifier.size(1.dp, 34.dp).background(Home.Hairline).align(Alignment.CenterVertically))
                SummaryStat(cache?.let(::size) ?: "—", "Caché\ntemporal")
            }
            SectionHeader("Editor")
            ToggleSettingRow(
                label = "Enlace de elementos",
                description = "Los textos, audios y capas siguen al clip principal al moverlo",
                checked = linkageOn,
                onToggle = {
                    val next = !linkageOn
                    linkageOn = next
                    prefs.edit().putBoolean("linkage", next).apply()
                    runCatching { io.github.artcraftandroid.capcraft.core.setLinkage(next) }
                    onCleared(if (next) "Enlace activado" else "Enlace desactivado")
                },
            )
            SectionHeader("Almacenamiento")
            SettingRow("Limpiar caché", cache?.let(::size) ?: "") { clearing = true }
            SettingRow(
                label = "Ver papelera",
                value = if (trash.isEmpty()) "Vacía" else "${trash.size} elemento${if (trash.size == 1) "" else "s"}",
                onClick = onOpenTrash,
            )
            if (trash.isNotEmpty()) {
                SettingRow("Vaciar papelera", size(trashBytes)) { emptyingTrash = true }
            }
            SectionHeader("Información")
            SettingRow("Repositorio en GitHub", null) {
                runCatching {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(SOURCE_URL)))
                }
            }
            SettingRow("Licencia", null, onLicences)
            SettingRow("Acerca de NexCut", null, onAbout)
            SettingRow("Versión", version, null)
        }
    }
    if (clearing) {
        HomeConfirm(
            text = "¿Limpiar la caché? Las vistas previas y formas de onda se volverán a crear cuando hagan falta; tus proyectos se conservan.",
            confirm = "Limpiar",
            onDismiss = { clearing = false },
        ) {
            clearing = false
            scope.launch {
                val freed = withContext(Threads.commands) { clearCaches(context) }
                cache = withContext(Threads.commands) { cacheSize(context) }
                onCleared("Se liberaron ${size(freed)}")
            }
        }
    }
    if (emptyingTrash) {
        HomeConfirm(
            text = "¿Vaciar la papelera definitivamente? Se eliminarán ${trash.size} proyecto${if (trash.size == 1) "" else "s"} y no se podrá deshacer.",
            confirm = "Vaciar",
            onDismiss = { emptyingTrash = false },
        ) {
            emptyingTrash = false
            scope.launch {
                val toDelete = trash.map { it.path }
                withContext(Threads.commands) { toDelete.forEach { runCatching { deleteProject(it) } } }
                onTrashEmptied("Papelera vaciada")
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title.uppercase(Locale.getDefault()),
        style = ink(12f, FontWeight.SemiBold, Home.Muted).copy(letterSpacing = 0.6.sp),
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp),
    )
}

@Composable
private fun SummaryStat(value: String, caption: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = ink(17f, FontWeight.Bold), maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            caption,
            style = ink(11.5f, color = Home.Muted).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            maxLines = 2,
        )
    }
}

@Composable
private fun ToggleSettingRow(label: String, description: String, checked: Boolean, onToggle: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onToggle)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(label, style = ink(16f))
                Spacer(Modifier.height(2.dp))
                Text(description, style = ink(12.5f, color = Home.Muted))
            }
            Box(
                Modifier.size(46.dp, 26.dp).clip(RoundedCornerShape(13.dp))
                    .background(if (checked) Palette.Accent else Home.Ring)
                    .padding(3.dp),
            ) {
                Box(
                    Modifier.size(20.dp).align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color.White),
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Home.Hairline))
    }
}

private fun appVersion(context: android.content.Context): String {
    val raw = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
        ?.takeIf { it.isNotBlank() } ?: "26.7.0-VN"
    return if (raw.startsWith("v", ignoreCase = true)) raw else "v$raw"
}

/** One settings row: the label, then a value or (when it opens something) a chevron. */
@Composable
private fun SettingRow(label: String, value: String?, onClick: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = ink(16f), modifier = Modifier.weight(1f))
            if (!value.isNullOrEmpty()) Text(value, style = ink(14.5f, color = Home.Muted))
            if (onClick != null && value == null) Glyph(LucideIcons.ChevronRight, Home.Muted, size = 20.dp)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Home.Hairline))
    }
}

/** A page over the tabs, with a back chevron and a title. */
@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Home.Background).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
            Text(title, style = ink(17f, FontWeight.SemiBold))
            Box(Modifier.align(Alignment.CenterStart).padding(start = 4.dp).size(44.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Glyph(LucideIcons.ChevronLeft, Home.Ink, size = 24.dp, description = "Atrás")
            }
        }
        content()
    }
}

/** Where the APK downloads and creator profile live. */
private const val OWNER_URL = "https://github.com/vexaryxy"
private const val SOURCE_URL = "https://github.com/vexaryxy/NexCut_Apk"

/** About NexCut and its creator, Veyrion. */
@Composable
private fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember { appVersion(context) }
    Page("Acerca de NexCut", onBack) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            Text("NexCut", style = ink(26f, FontWeight.Bold))
            Spacer(Modifier.height(6.dp))
            Text("Versión $version", style = ink(13f, color = Home.Muted))
            Spacer(Modifier.height(28.dp))
            Text(
                "Editor de vídeo y foto que guarda y procesa tus proyectos directamente en tu teléfono, creado bajo la identidad de Veyrion.",
                style = ink(13f, color = Home.Muted).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
            Spacer(Modifier.height(24.dp))
            Text("Creador", style = ink(13f, color = Home.Muted))
            Spacer(Modifier.height(4.dp))
            Text(
                "Veyrion (${OWNER_URL.removePrefix("https://")})",
                style = ink(14f, FontWeight.SemiBold).copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
                modifier = Modifier.clickable {
                    runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(OWNER_URL))) }
                }.padding(8.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text("Descargas del APK", style = ink(13f, color = Home.Muted))
            Spacer(Modifier.height(4.dp))
            Text(
                SOURCE_URL.removePrefix("https://"),
                style = ink(14f, FontWeight.SemiBold).copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
                modifier = Modifier.clickable {
                    runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(SOURCE_URL))) }
                }.padding(8.dp),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "Copyright © 2026 VEYRION. All rights reserved.",
                style = ink(12f, color = Home.Muted).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
        }
    }
}

/** How much the engine could make again if it were deleted (see [clearCaches]). */
private fun cacheSize(context: android.content.Context): Long {
    fun sizeOf(f: java.io.File): Long = if (f.isDirectory) f.listFiles().orEmpty().sumOf { sizeOf(it) } else f.length()
    val app = context.cacheDir.listFiles().orEmpty().filter { it.name != "exports" }.sumOf { sizeOf(it) }
    val projects = java.io.File(context.filesDir, "projects").listFiles().orEmpty().sumOf { p ->
        java.io.File(p, "cache").listFiles().orEmpty().filterNot(::kept).sumOf(::sizeOf)
    }
    return app + projects
}

/** A file in a project's cache that a clip shows instead of its media (a reversed, enhanced or steadied copy): never cleared. */
private fun kept(f: java.io.File): Boolean = listOf("reverse-", "enhance-", "stabilize-").any { f.name.startsWith(it) } && !f.name.contains(".part.")

/** Deletes what the engine can make again: the app's cache and each project's cache folder. */
private fun clearCaches(context: android.content.Context): Long {
    fun sizeOf(f: java.io.File): Long = if (f.isDirectory) f.listFiles().orEmpty().sumOf { sizeOf(it) } else f.length()
    var freed = 0L
    context.cacheDir.listFiles().orEmpty().filter { it.name != "exports" }.forEach { freed += sizeOf(it); it.deleteRecursively() }
    java.io.File(context.filesDir, "projects").listFiles().orEmpty().forEach { p ->
        java.io.File(p, "cache").listFiles().orEmpty().filterNot(::kept).forEach { freed += sizeOf(it); it.deleteRecursively() }
    }
    return freed
}

/** The app's license screen. */
@Composable
private fun LicencesScreen(onBack: () -> Unit) {
    Page("Licencia", onBack = onBack) {
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(
                NEXCUT_LICENSE,
                style = ink(13.5f).copy(lineHeight = 20.sp),
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
    }
}

private const val NEXCUT_LICENSE = """NEXCUT SOFTWARE LICENSE
VEYRION — VERSION 1.0
Copyright © 2026 VEYRION. All rights reserved.

1. PROPIEDAD INTELECTUAL
NEXCUT es un proyecto de software desarrollado y personalizado bajo la identidad de VEYRION.
El nombre NEXCUT, su identidad visual, logotipos, diseños originales y materiales propios están protegidos por las leyes aplicables de propiedad intelectual.

2. PERMISO DE USO
Se permite a los usuarios descargar, instalar y utilizar NEXCUT para fines personales y comerciales, de acuerdo con las condiciones de esta licencia.

3. RESTRICCIONES
Sin autorización previa del titular de los derechos correspondientes, no se permite:
- Redistribuir copias modificadas de los componentes originales de VEYRION cuando estén protegidos por esta licencia.
- Utilizar la identidad, el nombre o los logotipos de NEXCUT para crear versiones que aparenten ser oficiales.
- Eliminar los avisos de copyright de los materiales originales de VEYRION.
- Comercializar o sublicenciar los materiales propietarios de VEYRION.

4. COMPONENTES DE TERCEROS
Los componentes, bibliotecas y códigos procedentes de terceros mantienen sus respectivas licencias originales.
Esta licencia no modifica ni sustituye los derechos concedidos por dichas licencias.

5. GARANTÍA Y RESPONSABILIDAD
NEXCUT se proporciona tal como está, sin garantías de funcionamiento ininterrumpido o ausencia de errores, en la medida permitida por la legislación aplicable.

6. DERECHOS RESERVADOS
Todos los derechos no concedidos expresamente en esta licencia quedan reservados a sus respectivos titulares.

7. AUTOR Y TITULAR DE LA IDENTIDAD
Nombre: VEYRION
Software: NEXCUT
Licencia: NEXCUT Software License
Versión: 1.0
Año: 2026
Copyright © 2026 VEYRION. All rights reserved."""

// ── Sheets and dialogs ──

/** A dimmed backdrop that closes what sits on it when tapped. */
@Composable
private fun Scrim(onDismiss: () -> Unit, alignment: Alignment, content: @Composable () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color(0x66000000)).clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
        ),
        contentAlignment = alignment,
    ) {
        Box(Modifier.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}) {
            content()
        }
    }
}

/** How long ago a project was changed, briefly. */
private fun ago(ms: Long): String {
    val minutes = (System.currentTimeMillis() - ms) / 60_000
    return when {
        minutes < 1 -> "justo ahora"
        minutes < 60 -> "hace ${minutes}m"
        minutes < 60 * 24 -> "hace ${minutes / 60}h"
        minutes < 60 * 24 * 30 -> "hace ${minutes / (60 * 24)}d"
        else -> stamp(ms).substringBefore(' ')
    }
}

/** A trashed project's menu: put it back, or delete it for good. */
@Composable
private fun TrashSheet(p: ProjectSummary, onDismiss: () -> Unit, onRestore: () -> Unit, onDelete: () -> Unit) {
    val cover = rememberCover(p)
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(Home.Sheet)
                .navigationBarsPadding().padding(bottom = 12.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Home.Grabber))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)).background(Home.Tile)) {
                    cover?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(p.name.ifBlank { "Sin título" }, style = ink(15f, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(size(p.sizeBytes), style = ink(12f, color = Home.Muted))
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).height(1.dp).background(Home.Hairline))
            SheetRow(LucideIcons.RotateCcw, "Restaurar", onRestore)
            SheetRow(LucideIcons.Trash2, "Eliminar definitivamente", onDelete)
        }
    }
}

/** A project's menu: its cover and name at the top, then one row an action. */
@Composable
private fun ProjectSheet(p: ProjectSummary, onDismiss: () -> Unit, onRename: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    val cover = rememberCover(p)
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(Home.Sheet)
                .navigationBarsPadding().padding(bottom = 12.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Home.Grabber))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)).background(Home.Tile)) {
                    cover?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(p.name.ifBlank { "Sin título" }, style = ink(15f, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text("${size(p.sizeBytes)} · Actualizado ${ago(p.modifiedMs)}", style = ink(12f, color = Home.Muted))
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).height(1.dp).background(Home.Hairline))
            SheetRow(LucideIcons.Pencil, "Renombrar", onRename)
            SheetRow(LucideIcons.Copy, "Duplicar", onDuplicate)
            SheetRow(LucideIcons.Trash2, "Eliminar", onDelete)
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(54.dp).clickable(onClick = onClick).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, Home.Ink, size = 22.dp)
        Spacer(Modifier.width(14.dp))
        Text(label, style = ink(16f))
    }
}

/** Renaming, in a sheet over the keyboard: the name to change and a Confirm button. */
@Composable
private fun RenameSheet(current: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(current, androidx.compose.ui.text.TextRange(current.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(Home.Sheet)
                .navigationBarsPadding().imePadding().padding(horizontal = 16.dp).padding(bottom = 12.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
                Text("Renombrar", style = ink(16f, FontWeight.Bold))
                Box(Modifier.align(Alignment.CenterEnd).size(40.dp).clickable(onClick = onDismiss), contentAlignment = Alignment.CenterEnd) {
                    Glyph(LucideIcons.X, Home.Ink, size = 22.dp, description = "Cerrar")
                }
            }
            Row(
                Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(6.dp)).background(Home.Field).padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.copy(text = it.text.take(50)) },
                    singleLine = true,
                    textStyle = ink(15f),
                    cursorBrush = SolidColor(Palette.Accent),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                )
                if (text.text.isNotEmpty()) {
                    Box(Modifier.size(34.dp).clickable { text = androidx.compose.ui.text.input.TextFieldValue("") }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).background(Home.Ring), contentAlignment = Alignment.Center) {
                            Glyph(LucideIcons.X, Color.White, size = 12.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            val ok = text.text.isNotBlank()
            Box(
                Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(6.dp))
                    .background(if (ok) Palette.Accent else Palette.Accent.copy(alpha = 0.4f))
                    .clickable(enabled = ok) { onDone(text.text.trim()) },
                contentAlignment = Alignment.Center,
            ) { Text("Confirmar", style = ink(15f, FontWeight.Medium, Color.White)) }
        }
    }
}

/** A question in a card: Cancel, or the action. */
@Composable
private fun HomeConfirm(text: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Scrim(onDismiss, Alignment.Center) {
        Column(
            Modifier.padding(horizontal = 40.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Home.Sheet).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text, style = ink(16f).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(6.dp)).background(Home.Field).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text("Cancelar", style = ink(15f, FontWeight.Medium)) }
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(6.dp)).background(Palette.Accent).clickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) { Text(confirm, style = ink(15f, FontWeight.Medium, Color.White)) }
            }
        }
    }
}
