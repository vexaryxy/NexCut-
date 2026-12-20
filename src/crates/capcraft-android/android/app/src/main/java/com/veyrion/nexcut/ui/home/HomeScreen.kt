package com.veyrion.nexcut.ui.home

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.veyrion.nexcut.core.ProjectSummary
import com.veyrion.nexcut.core.createProject
import com.veyrion.nexcut.core.deleteProject
import com.veyrion.nexcut.core.listTrash
import com.veyrion.nexcut.core.restoreProject
import com.veyrion.nexcut.core.trashProject
import com.veyrion.nexcut.core.duplicateProject
import com.veyrion.nexcut.core.listProjects
import com.veyrion.nexcut.core.renameProject
import com.veyrion.nexcut.engine.Threads
import com.veyrion.nexcut.engine.clock
import com.veyrion.nexcut.engine.userMessage
import com.veyrion.nexcut.R
import com.veyrion.nexcut.ui.Glyph
import com.veyrion.nexcut.ui.LucideIcons
import com.veyrion.nexcut.ui.MaterialIcons
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Radii
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.common.PrimaryButton
import com.veyrion.nexcut.ui.common.SecondaryButton
import com.veyrion.nexcut.ui.common.Toast
import com.veyrion.nexcut.ui.common.pressScale
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.veyrion.nexcut.account.AccountScreen
import com.veyrion.nexcut.account.AdminPanelScreen
import com.veyrion.nexcut.account.CoinBalanceChip
import com.veyrion.nexcut.account.CoinPriceBadge
import com.veyrion.nexcut.account.ConfirmChargeDialog
import com.veyrion.nexcut.account.NexCutEconomy
import com.veyrion.nexcut.account.RewardCodesCard
import com.veyrion.nexcut.account.RewardsScreen
import com.veyrion.nexcut.account.StreakHeaderChip
import com.veyrion.nexcut.account.formatNc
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
    Wash = listOf(Color(0xFF1F1A10), Color(0xFF060608)),
    Round = Color(0xFF1C1C26),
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
    var showAccount by remember { mutableStateOf(false) }
    var showRewards by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    /** 0 Edit, 1 Projects, 2 Store, 3 Settings. */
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

    LaunchedEffect(NexCutEconomy.lastNotice) {
        val n = NexCutEconomy.lastNotice
        if (!n.isNullOrBlank()) {
            message = n
            NexCutEconomy.lastNotice = null
        }
    }

    // Light bars over the light pages, light icons over the picture at the top of Edit and over the
    // dark pages; dark again for the editor.
    val activity = LocalContext.current as? ComponentActivity
    val overPicture = tab == 0 && !licences && !about && !showAccount && !showRewards && !showAdmin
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
            }.onSuccess {
                NexCutEconomy.trackAction("project_created", it.path, eventId = it.path)
                edit(it.path, uris, then)
            }.onFailure { message = it.userMessage }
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
    fun pick(kinds: com.veyrion.nexcut.ui.common.MediaKinds) =
        com.veyrion.nexcut.ui.common.MediaPick.open(kinds, multiple = true, onCancel = { tool = null }) { uris ->
            val then = tool
            tool = null
            startProject(uris, then)
        }
    fun newVideo() = pick(com.veyrion.nexcut.ui.common.MediaKinds.BOTH)
    fun shortcut(id: String, videoOnly: Boolean) {
        tool = id
        pick(if (videoOnly) com.veyrion.nexcut.ui.common.MediaKinds.VIDEO else com.veyrion.nexcut.ui.common.MediaKinds.BOTH)
    }

    var audioTools by remember { mutableStateOf(false) }
    var photoTools by remember { mutableStateOf(false) }
    var pendingCharge by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    fun requestToolCharge(id: String, label: String, action: () -> Unit) {
        val priceKey = "tool:$id"
        pendingCharge = Triple(priceKey, label, action)
    }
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
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { if (forward) it / 16 else -it / 16 }) togetherWith
                            (fadeOut(tween(140)) + slideOutHorizontally(tween(160)) { if (forward) -it / 20 else it / 20 })
                    },
                    label = "home_tabs",
                ) { activeTab ->
                    when (activeTab) {
                        0 -> EditTab(
                            projects = projects.orEmpty(),
                            onNewVideo = ::newVideo,
                            onCaptions = {
                                // Edit photo: a photo of the phone's, opened as the editor's picture
                                tool = "photo"
                                com.veyrion.nexcut.ui.common.MediaPick.open(
                                    com.veyrion.nexcut.ui.common.MediaKinds.IMAGE,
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
                            onShortcut = { s ->
                                when (s.id) {
                                    "camera" -> requestToolCharge(s.id, s.label) { shoot() }
                                    "audiotools" -> audioTools = true
                                    "phototools" -> photoTools = true
                                    else -> requestToolCharge(s.id, s.label) { shortcut(s.id, s.videoOnly) }
                                }
                            },
                            onOpen = { edit(it.path, emptyList(), null) },
                            onAllProjects = { tab = 1 },
                            onSearch = { tab = 1; searching = true },
                            onOpenRewards = { showRewards = true },
                            onOpenAccount = { showAccount = true },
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
                            onOpenAccount = { showAccount = true },
                            onOpenRewards = { showRewards = true },
                            onOpenAdmin = { showAdmin = true },
                            onLicences = { licences = true },
                            onAbout = { about = true },
                            onCleared = { message = it },
                        )
                    }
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

        AnimatedVisibility(
            visible = audioTools,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160)),
        ) {
            ToolsSheet("Herramientas de audio", AUDIO_TOOLS, onClose = { audioTools = false }) { id ->
                audioTools = false
                val label = AUDIO_TOOLS.firstOrNull { it.first == id }?.second ?: id
                requestToolCharge(id, label) { shortcut(id, videoOnly = true) }
            }
        }
        AnimatedVisibility(
            visible = photoTools,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160)),
        ) {
            ToolsSheet("Herramientas de foto", PHOTO_TOOLS, onClose = { photoTools = false }) { id ->
                photoTools = false
                val label = PHOTO_TOOLS.firstOrNull { it.first == id }?.second ?: id
                requestToolCharge(id, label) {
                    val kinds = when (id) {
                        "collage" -> com.veyrion.nexcut.ui.common.MediaKinds.BOTH
                        "lighting" -> com.veyrion.nexcut.ui.common.MediaKinds.IMAGE
                        else -> com.veyrion.nexcut.ui.common.MediaKinds.VIDEO
                    }
                    com.veyrion.nexcut.ui.common.MediaPick.open(kinds, multiple = id == "collage", onCancel = {}) { uris ->
                        startProject(uris.take(9), id)
                    }
                }
            }
        }

        pendingCharge?.let { (priceKey, label, action) ->
            val price = NexCutEconomy.priceOf(priceKey)
            ConfirmChargeDialog(
                title = label,
                price = price,
                balance = NexCutEconomy.balance,
                subtitle = "Se descontarán $price NC al usar esta herramienta",
                confirmLabel = "Usar ($price NC)",
                onDismiss = { pendingCharge = null },
                onConfirm = {
                    pendingCharge = null
                    val chargeKey = "home:$priceKey:${System.currentTimeMillis() / 60_000L}"
                    NexCutEconomy.chargeAndRun(
                        priceKey = priceKey,
                        chargeKey = chargeKey,
                        label = "Herramienta: $label",
                        onError = { message = it },
                    ) {
                        action()
                    }
                },
            )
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
                destructive = true,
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
        AnimatedVisibility(
            visible = about,
            enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(150)),
        ) { AboutScreen(onBack = { about = false }) }
        AnimatedVisibility(
            visible = licences,
            enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(150)),
        ) { LicencesScreen(onBack = { licences = false }) }
        AnimatedVisibility(
            visible = showAccount,
            enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(150)),
        ) {
            AccountScreen(
                onBack = { showAccount = false },
                onOpenRewards = {
                    showAccount = false
                    showRewards = true
                },
                onOpenAdmin = {
                    showAccount = false
                    showAdmin = true
                },
            )
        }
        AnimatedVisibility(
            visible = showRewards,
            enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(150)),
        ) {
            RewardsScreen(
                onBack = { showRewards = false },
                onOpenAccount = {
                    showRewards = false
                    showAccount = true
                },
                onMessage = { message = it },
            )
        }
        AnimatedVisibility(
            visible = showAdmin,
            enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(180)) { it / 6 } + fadeOut(tween(150)),
        ) {
            AdminPanelScreen(
                onBack = { showAdmin = false },
                onMessage = { message = it },
            )
        }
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
    onOpenRewards: () -> Unit,
    onOpenAccount: () -> Unit,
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
        // Top Studio Header bar (obsidian + champagne gold crest, no CapCut hero bleed)
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF14110B), Home.Background)))
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().height(58.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp, end = 12.dp),
                    ) {
                        Text(
                            "NEXCUT",
                            style = ink(20f, FontWeight.ExtraBold, Palette.Text).copy(letterSpacing = 3.2.sp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "STUDIO",
                            style = ink(8f, FontWeight.ExtraBold, Palette.OnAccent).copy(letterSpacing = 1.sp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Palette.Accent)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                    SantaHatMark(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp, 14.dp),
                        tilt = 20f,
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StreakHeaderChip(
                        streakDays = NexCutEconomy.streakDays,
                        canClaim = NexCutEconomy.canClaimDaily,
                        onClick = onOpenRewards,
                    )
                    CoinBalanceChip(
                        balance = NexCutEconomy.balance,
                        signedIn = NexCutEconomy.isSignedIn,
                        onClick = onOpenAccount,
                    )
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Palette.SurfaceCard)
                            .border(0.75.dp, Palette.HairlineStrong, RoundedCornerShape(10.dp))
                            .clickable(onClick = onSearch),
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph(LucideIcons.Search, Palette.Gold, size = 16.dp, description = "Buscar proyectos")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Signature Studio Command Deck (framed card replacing CapCut's full-bleed blue banner)
            val deckShape = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(deckShape)
                    .border(1.dp, Palette.Accent.copy(alpha = 0.36f), deckShape),
            ) {
                HeroArt(
                    snowPhase = snowPhase,
                    twinklePhase = twinklePhase,
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x660B0A08), Color(0xCC0C0B0F), Color(0xEB0E0D12)),
                            ),
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SparkleStar(
                                    color = Palette.Gold,
                                    pulse = 0.65f + 0.35f * kotlin.math.sin(twinklePhase),
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    "MESA DE EDICIÓN",
                                    style = ink(9.5f, FontWeight.Bold, Palette.Accent).copy(letterSpacing = 2.sp),
                                )
                            }
                            Text(
                                "Crea una pieza cinematográfica",
                                style = ink(20f, FontWeight.Bold, Palette.Text).copy(letterSpacing = (-0.3).sp),
                            )
                        }
                        BaubleMark(
                            color = Palette.Ruby,
                            twinkle = 0.65f + 0.35f * kotlin.math.cos(twinklePhase),
                            modifier = Modifier.size(16.dp, 26.dp),
                        )
                    }

                    // Primary full-width brushed champagne gold Launch Bar
                    val launchShape = RoundedCornerShape(14.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .clip(launchShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFF2D479), Color(0xFFD8B454), Color(0xFFB89130)),
                                ),
                            )
                            .border(0.75.dp, Color(0xFFFFF3C4).copy(alpha = 0.55f), launchShape)
                            .clickable(onClick = onNewVideo)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF141005)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Glyph(LucideIcons.Plus, Palette.Gold, size = 20.dp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Nuevo proyecto de vídeo",
                                style = ink(15f, FontWeight.ExtraBold, Palette.OnAccent),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Línea multipista, audio, color y efectos",
                                style = ink(11f, FontWeight.Medium, Color(0xFF2B220B)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(Color(0x28141005)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Glyph(LucideIcons.ChevronRight, Palette.OnAccent, size = 16.dp)
                        }
                    }

                    // Dual secondary studio bar (Photo + Projects count)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        val subShape = RoundedCornerShape(12.dp)
                        Row(
                            Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(subShape)
                                .background(Color(0xCC181822))
                                .border(0.75.dp, Palette.HairlineStrong, subShape)
                                .clickable(onClick = onCaptions)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Glyph(LucideIcons.Image, Palette.Gold, size = 17.dp)
                            Text(
                                "Editar foto",
                                style = ink(12.5f, FontWeight.SemiBold, Palette.Text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(subShape)
                                .background(Color(0xCC181822))
                                .border(0.75.dp, Palette.HairlineSubtle, subShape)
                                .clickable(onClick = onAllProjects)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Glyph(LucideIcons.FolderOpen, Palette.Accent, size = 17.dp)
                            Text(
                                if (projects.isEmpty()) "Proyectos" else "Proyectos (${projects.size})",
                                style = ink(12.5f, FontWeight.SemiBold, Palette.Text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        if (projects.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(3.dp, 14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Palette.Accent),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "RECIENTES",
                    style = ink(11.5f, FontWeight.Bold, Palette.Text).copy(letterSpacing = 1.6.sp),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Palette.Gold.copy(alpha = 0.65f + 0.35f * kotlin.math.sin(twinklePhase * 1.4f))),
                )
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAllProjects)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Ver archivo", style = ink(12f, FontWeight.SemiBold, Palette.Accent))
                    Spacer(Modifier.width(2.dp))
                    Glyph(LucideIcons.ChevronRight, Palette.Accent, size = 14.dp)
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(projects.take(12), key = { it.path }) { p -> StripTile(p) { onOpen(p) } }
            }
            Spacer(Modifier.height(18.dp))
        }

        // 2-Column Horizontal Studio Tools Matrix (replaces CapCut's 3-col square icon grid)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(3.dp, 14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Palette.Accent),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "ESTUDIO DE HERRAMIENTAS",
                style = ink(11.5f, FontWeight.Bold, Palette.Text).copy(letterSpacing = 1.6.sp),
            )
            Spacer(Modifier.width(6.dp))
            SparkleStar(
                color = Palette.Gold,
                pulse = 0.55f + 0.45f * kotlin.math.cos(twinklePhase * 0.9f),
                modifier = Modifier.size(11.dp),
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            SHORTCUTS.chunked(2).forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    row.forEach { s ->
                        val price = NexCutEconomy.priceOf("tool:${s.id}")
                        val tileShape = RoundedCornerShape(14.dp)
                        Row(
                            Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clip(tileShape)
                                .background(
                                    Brush.linearGradient(listOf(Palette.SurfaceElevated, Palette.SurfaceCard)),
                                )
                                .border(0.75.dp, Palette.HairlineSubtle, tileShape)
                                .clickable { onShortcut(s) }
                                .padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Palette.AccentSoft)
                                    .border(0.6.dp, Palette.Accent.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Glyph(s.icon, Palette.Gold, size = 17.dp)
                            }
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    s.label,
                                    style = ink(12.5f, FontWeight.SemiBold, Palette.Text),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                CoinPriceBadge(price = price, compact = true)
                            }
                        }
                    }
                    repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        RewardCodesCard(
            modifier = Modifier.padding(horizontal = 16.dp),
            compact = true,
            onMessage = { NexCutEconomy.lastNotice = it },
        )
        Spacer(Modifier.height(20.dp))
    }
}

/**
 * Audio & photo tools overlay: a deep obsidian frosted sheet over Home, with modern card rows,
 * icons, descriptions, and a sleek circular close button.
 */
@Composable
private fun ToolsSheet(title: String, tools: List<Triple<String, String, String>>, onClose: () -> Unit, onTool: (String) -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xEE14110B), Color(0xF50B0B10), Color(0xFA060608))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .navigationBarsPadding()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SparkleStar(color = Palette.Accent, pulse = 0.9f, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = ink(22f, FontWeight.Bold, Color.White))
            }
            Spacer(Modifier.height(16.dp))
            tools.forEach { (id, name, line) ->
                val shape = RoundedCornerShape(Radii.Card)
                val source = remember(id) { MutableInteractionSource() }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .pressScale(source, 0.975f)
                        .clip(shape)
                        .background(Palette.SurfaceElevated.copy(alpha = 0.92f))
                        .border(0.75.dp, Palette.HairlineSubtle, shape)
                        .clickable(interactionSource = source, indication = null) { onTool(id) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Palette.AccentSoft)
                            .border(0.75.dp, Palette.Accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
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
                            Palette.Accent,
                            size = 21.dp,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = ink(15.5f, FontWeight.SemiBold, Color.White))
                        Spacer(Modifier.height(2.dp))
                        Text(line, style = ink(12.5f, color = Palette.TextSecondary), maxLines = 2)
                    }
                    Spacer(Modifier.width(8.dp))
                    CoinPriceBadge(price = NexCutEconomy.priceOf("tool:$id"))
                    Spacer(Modifier.width(6.dp))
                    Glyph(LucideIcons.ChevronRight, Palette.TextTertiary, size = 18.dp)
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(6.dp))
            val closeSource = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(48.dp)
                    .pressScale(closeSource, 0.92f)
                    .clip(CircleShape)
                    .background(Palette.SurfaceCard)
                    .border(0.75.dp, Palette.HairlineStrong, CircleShape)
                    .clickable(interactionSource = closeSource, indication = null, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Glyph(LucideIcons.X, Color.White, size = 20.dp, description = "Cerrar") }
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

        // Deep obsidian studio sky with warm champagne gold & subtle ruby ambiance
        drawRect(
            Brush.verticalGradient(
                listOf(
                    Color(0xFF1B150B),
                    Color(0xFF151210),
                    Color(0xFF190E14),
                    Color(0xFF0A090B),
                    page,
                ),
                startY = 0f,
                endY = h,
            ),
        )
        // Soft golden studio ambient glows
        drawCircle(
            Brush.radialGradient(listOf(Color(0x45D8B454), Color.Transparent), Offset(w * 0.84f, h * 0.22f), w * 0.48f),
            w * 0.48f,
            Offset(w * 0.84f, h * 0.22f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x2BC84B59), Color.Transparent), Offset(w * 0.14f, h * 0.36f), w * 0.40f),
            w * 0.40f,
            Offset(w * 0.14f, h * 0.36f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x26F2D479), Color.Transparent), Offset(w * 0.56f, h * 0.26f), w * 0.42f),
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
            Color(0xFFF2D479),
            Color(0xFFC84B59),
            Color(0xFFD8B454),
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
            Triple(0.005f, 0.115f, Color(0xFFD8B454)),
            Triple(-0.025f, 0.165f, Color(0xFFFFE599)),
            Triple(0.035f, 0.178f, Color(0xFFFF595E)),
            Triple(-0.008f, 0.238f, Color(0xFFFFE599)),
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
        drawRoundRect(Color(0xFF2F2614), Offset(treeX + w * 0.034f, giftY + 4f), Size(w * 0.044f, h * 0.031f), CornerRadius(3f))
        drawRect(Palette.Gold.copy(alpha = 0.85f), Offset(treeX + w * 0.053f, giftY + 4f), Size(3f, h * 0.031f))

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
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(90.dp, 114.dp)
            .clip(shape)
            .background(Palette.SurfaceCard)
            .border(0.85.dp, Palette.Accent.copy(alpha = 0.26f), shape)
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
    // All, Video and Photo filter chips
    var kind by remember { mutableIntStateOf(0) }
    val shown = projects?.let { list ->
        val sorted = when (kind) {
            1 -> list.filter { !isPhoto(it) }
            2 -> list.filter { isPhoto(it) }
            else -> list
        }
        if (searching && query.isNotBlank()) sorted.filter { it.name.contains(query.trim(), ignoreCase = true) } else sorted
    }
    Box(Modifier.fillMaxSize().background(Home.Background), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().widthIn(max = 680.dp).statusBarsPadding()) {
            // Header bar with search field or circular search button
            Row(
                Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (searching) {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                    Row(
                        Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(Radii.Input))
                            .background(Palette.SurfaceCard)
                            .border(0.75.dp, Palette.Accent.copy(alpha = 0.45f), RoundedCornerShape(Radii.Input))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(LucideIcons.Search, Palette.Accent, size = 17.dp)
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text("Buscar proyectos", style = ink(14.5f, color = Palette.TextSecondary))
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = ink(14.5f),
                                cursorBrush = SolidColor(Palette.Accent),
                                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                            )
                        }
                        if (query.isNotEmpty()) {
                            Box(Modifier.size(26.dp).clickable { query = "" }, contentAlignment = Alignment.Center) {
                                Glyph(LucideIcons.X, Palette.TextSecondary, size = 14.dp, description = "Limpiar")
                            }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Cancelar",
                        style = ink(14f, FontWeight.Medium, Palette.Accent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { query = ""; onSearching(false) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                } else {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Text("Proyectos", style = ink(22f, FontWeight.Bold, Color.White))
                        Spacer(Modifier.width(7.dp))
                        SparkleStar(color = Palette.Gold, pulse = 0.85f, modifier = Modifier.size(12.dp))
                    }
                    val searchSource = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .size(38.dp)
                            .pressScale(searchSource, 0.92f)
                            .clip(CircleShape)
                            .background(Palette.SurfaceCard)
                            .border(0.75.dp, Palette.HairlineSubtle, CircleShape)
                            .clickable(interactionSource = searchSource, indication = null) { onSearching(true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph(LucideIcons.Search, Color.White, size = 18.dp, description = "Buscar proyectos")
                    }
                }
            }
            // Local / Trash shelves with active cyan indicator & counts
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                listOf(
                    Triple("Local", false, projects?.size ?: 0),
                    Triple("Papelera", true, trash?.size ?: 0),
                ).forEach { (label, isTrash, count) ->
                    val on = showingTrash == isTrash
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .clickable { onShowTrash(isTrash) }
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                label,
                                style = ink(
                                    14.5f,
                                    if (on) FontWeight.SemiBold else FontWeight.Medium,
                                    if (on) Palette.Accent else Palette.TextSecondary,
                                ),
                            )
                            if (count > 0) {
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "$count",
                                    style = ink(
                                        11f,
                                        FontWeight.SemiBold,
                                        if (on) Palette.Accent else Palette.TextTertiary,
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (on) Palette.AccentSoft else Palette.SurfaceCard)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier
                                .width(34.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (on) Palette.Accent else Color.Transparent),
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.HairlineSubtle))
            if (showingTrash) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(Radii.Tile))
                        .background(Palette.SurfaceCard)
                        .border(0.75.dp, Palette.HairlineSubtle, RoundedCornerShape(Radii.Tile))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Glyph(LucideIcons.Info, Palette.TextSecondary, size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Los proyectos aquí se eliminan definitivamente tras 30 días.",
                        style = ink(12.5f, color = Palette.TextSecondary),
                    )
                }
                val bin = trash
                when {
                    bin == null -> Unit
                    bin.isEmpty() -> EmptyStateBox(
                        icon = LucideIcons.Trash2,
                        title = "La papelera está vacía",
                        caption = "Los proyectos que elimines aparecerán aquí durante 30 días.",
                    )
                    else -> LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(bin, key = { it.path }) { p ->
                            ProjectRow(p, ticked = null, onOpen = { onTrashMenu(p) }, onMenu = { onTrashMenu(p) })
                        }
                    }
                }
                return@Column
            }
            if (!projects.isNullOrEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Todos", "Vídeo", "Foto").forEachIndexed { i, name ->
                            val active = i == kind
                            val chipShape = RoundedCornerShape(Radii.Chip)
                            Box(
                                Modifier
                                    .height(34.dp)
                                    .clip(chipShape)
                                    .background(if (active) Palette.AccentSoft else Palette.SurfaceCard)
                                    .border(
                                        if (active) 1.dp else 0.75.dp,
                                        if (active) Palette.Accent.copy(alpha = 0.6f) else Palette.HairlineSubtle,
                                        chipShape,
                                    )
                                    .clickable { kind = i }
                                    .padding(horizontal = 15.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    name,
                                    style = ink(
                                        13f,
                                        if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        if (active) Palette.Accent else Palette.TextSecondary,
                                    ),
                                )
                            }
                        }
                    }
                    Text(
                        if (managing == null) "Seleccionar" else "Listo",
                        style = ink(13.5f, FontWeight.SemiBold, if (managing != null) Palette.Accent else Palette.TextSecondary),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onManaging(if (managing == null) emptySet() else null) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            when {
                shown == null -> Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Palette.Accent, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                }
                shown.isEmpty() -> EmptyStateBox(
                    icon = if (searching && query.isNotBlank()) LucideIcons.Search else LucideIcons.Film,
                    title = if (searching && query.isNotBlank()) "Sin resultados" else "Aún no hay proyectos",
                    caption = if (searching && query.isNotBlank()) "No se encontraron proyectos que coincidan con tu búsqueda."
                    else "Pulsa «Crear» para comenzar tu próximo vídeo o foto.",
                )
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
            val fabSource = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .height(48.dp)
                    .pressScale(fabSource, 0.94f)
                    .clip(RoundedCornerShape(Radii.Pill))
                    .background(Palette.Accent)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(Radii.Pill))
                    .clickable(interactionSource = fabSource, indication = null, onClick = onCreate)
                    .padding(start = 14.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(Palette.OnAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(LucideIcons.Plus, Palette.Accent, size = 15.dp)
                }
                Spacer(Modifier.width(8.dp))
                Text("Crear", style = ink(15.5f, FontWeight.Bold, Palette.OnAccent))
            }
        }
    }
}

@Composable
private fun EmptyStateBox(icon: ImageVector, title: String, caption: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Palette.SurfaceCard)
                .border(0.75.dp, Palette.HairlineSubtle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(icon, Palette.TextSecondary, size = 26.dp)
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = ink(16f, FontWeight.SemiBold, Color.White))
        Spacer(Modifier.height(5.dp))
        Text(
            caption,
            style = ink(13f, color = Palette.TextSecondary).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
        )
    }
}

/** Whether [p] was made as a photo (Edit photo, Smart lighting, a collage of photos). */
private fun isPhoto(p: ProjectSummary) = java.io.File(p.path, com.veyrion.nexcut.ui.editor.PHOTO_MARK).exists()

@Composable
private fun ProjectRow(p: ProjectSummary, ticked: Boolean?, onOpen: () -> Unit, onMenu: () -> Unit) {
    val cover = rememberCover(p)
    val photo = isPhoto(p)
    val cardShape = RoundedCornerShape(Radii.Card)
    val source = remember(p.path) { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(source, 0.985f)
            .clip(cardShape)
            .background(if (ticked == true) Palette.AccentSoft else Palette.SurfaceCard)
            .border(
                if (ticked == true) 1.dp else 0.75.dp,
                if (ticked == true) Palette.Accent.copy(alpha = 0.55f) else Palette.HairlineSubtle,
                cardShape,
            )
            .clickable(interactionSource = source, indication = null, onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Palette.Card)
                .border(0.75.dp, Palette.HairlineSubtle, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (cover != null) {
                Image(cover.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Glyph(if (photo) LucideIcons.Image else LucideIcons.Film, Palette.TextSecondary, size = 24.dp)
            }
            // Small media-type badge on bottom-left of cover
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xB3000000)),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(if (photo) LucideIcons.Image else LucideIcons.Scissors, Color.White, size = 10.dp)
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                p.name.ifBlank { "Sin título" },
                style = ink(15f, FontWeight.SemiBold, Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(stamp(p.modifiedMs), style = ink(12f, color = Palette.TextSecondary))
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    size(p.sizeBytes),
                    style = ink(11f, FontWeight.Medium, Palette.TextSecondary),
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Palette.Card)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
                if (!photo && p.durationUs > 0L) {
                    Text(
                        clock(p.durationUs),
                        style = ink(11f, FontWeight.Medium, Palette.Accent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Palette.AccentSoft)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        if (ticked == null) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Palette.Card.copy(alpha = 0.7f))
                    .clickable(onClick = onMenu),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(LucideIcons.Ellipsis, Palette.TextSecondary, size = 18.dp, description = "Más")
            }
        } else {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (ticked) Palette.Accent else Color.Transparent)
                    .then(if (ticked) Modifier else Modifier.border(1.5.dp, Palette.TextTertiary, CircleShape)),
                contentAlignment = Alignment.Center,
            ) {
                if (ticked) Glyph(LucideIcons.Check, Palette.OnAccent, size = 15.dp)
            }
            Spacer(Modifier.width(6.dp))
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
    Column(Modifier.fillMaxWidth().background(Palette.SurfaceDark).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.HairlineSubtle))
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SecondaryButton(
                label = if (all) "Deseleccionar" else "Seleccionar todo",
                modifier = Modifier.height(40.dp),
                onClick = onAll,
            )
            Spacer(Modifier.weight(1f))
            PrimaryButton(
                label = "Eliminar ($count)",
                enabled = count > 0,
                destructive = true,
                modifier = Modifier.height(40.dp),
                onClick = onDelete,
            )
        }
    }
}

/** The project last opened in the editor this run, until the Projects tab is opened. */
private object JustEdited {
    var path by mutableStateOf<String?>(null)
}

/**
 * Detached floating obsidian-gold studio navigation capsule with active brushed-gold pill
 * and a whisper-light breathing gold hairline rim.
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
    val rimAlpha = 0.28f + 0.14f * (0.5f + 0.5f * kotlin.math.sin(barPhase))
    // Detached floating obsidian-gold studio navigation capsule (distinct from CapCut's flat bar)
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Palette.Black.copy(alpha = 0.92f), Palette.Black)))
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val barShape = RoundedCornerShape(26.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .height(62.dp)
                .clip(barShape)
                .background(Brush.verticalGradient(listOf(Color(0xF51A1922), Color(0xFA101016))))
                .border(0.9.dp, Palette.Accent.copy(alpha = rimAlpha), barShape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                Triple("Estudio", LucideIcons.Scissors, 0),
                Triple("Archivo", LucideIcons.Folder, 1),
                Triple("Ajustes", LucideIcons.Settings2, 2),
            ).forEach { (label, icon, i) ->
                val on = tab == i
                val pillShape = RoundedCornerShape(20.dp)
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(pillShape)
                        .background(
                            if (on) Brush.horizontalGradient(listOf(Color(0xFFF0D278), Color(0xFFD8B454)))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)),
                        )
                        .clickable { onTab(i) }
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val iconTint = if (on) Palette.OnAccent else Color(0xFF9F9A8C)
                    when {
                        i == 1 && on -> Glyph(MaterialIcons.FolderFill, iconTint, size = 18.dp)
                        i == 0 && on -> Glyph(MaterialIcons.ContentCut, iconTint, size = 17.dp)
                        i == 1 && cover != null -> Image(
                            cover.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(19.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .border(0.75.dp, Palette.Accent.copy(alpha = 0.35f), RoundedCornerShape(5.dp)),
                        )
                        else -> Glyph(icon, iconTint, size = 18.dp)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        label,
                        style = ink(
                            12f,
                            if (on) FontWeight.Bold else FontWeight.Medium,
                            if (on) Palette.OnAccent else Color(0xFF9F9A8C),
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// ── Ajustes ──

/** Categorized local settings, storage tools, and app information for NexCut. */
@Composable
private fun MeTab(
    projects: List<ProjectSummary>,
    trash: List<ProjectSummary>,
    onOpenTrash: () -> Unit,
    onTrashEmptied: (String) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenAdmin: () -> Unit,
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
    Box(Modifier.fillMaxSize().background(Home.Background), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().widthIn(max = 640.dp).statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ajustes", style = ink(22f, FontWeight.Bold, Color.White))
                Spacer(Modifier.width(7.dp))
                SparkleStar(color = Palette.Accent, pulse = 0.85f, modifier = Modifier.size(12.dp))
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                // Storage summary card with crisp icon badges
                val cardShape = RoundedCornerShape(Radii.Card)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 6.dp)
                        .clip(cardShape)
                        .background(Palette.SurfaceCard)
                        .border(0.75.dp, Palette.HairlineSubtle, cardShape)
                        .padding(vertical = 16.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SummaryStat(LucideIcons.Folder, Palette.Accent, "${projects.size}", "Proyectos · ${size(projectsBytes)}")
                    Box(Modifier.size(0.75.dp, 46.dp).background(Palette.HairlineSubtle).align(Alignment.CenterVertically))
                    SummaryStat(LucideIcons.Trash2, Palette.Ruby, "${trash.size}", "Papelera · ${size(trashBytes)}")
                    Box(Modifier.size(0.75.dp, 46.dp).background(Palette.HairlineSubtle).align(Alignment.CenterVertically))
                    SummaryStat(LucideIcons.Sparkles, Palette.Gold, cache?.let(::size) ?: "—", "Caché temporal")
                }

                SectionHeader("Cuenta y NEXCOINS")
                SettingsCard {
                    val currentUser = NexCutEconomy.user
                    if (currentUser == null) {
                        SettingRow(
                            icon = LucideIcons.UserRound,
                            iconTint = Palette.Accent,
                            label = "Iniciar sesión / Registrarse",
                            description = "Guarda tu saldo, racha y movimientos en tu cuenta NEXCUT",
                            value = null,
                            showDivider = true,
                            onClick = onOpenAccount,
                        )
                        SettingRow(
                            icon = LucideIcons.Star,
                            iconTint = Palette.Gold,
                            label = "Recompensas y racha diaria",
                            description = "Reclama 2.500 NC diarios y misiones",
                            value = "2.500 NC",
                            valuePill = true,
                            showDivider = false,
                            onClick = onOpenRewards,
                        )
                    } else {
                        SettingRow(
                            icon = LucideIcons.UserRound,
                            iconTint = Palette.Accent,
                            label = currentUser.name,
                            description = "${currentUser.email}${if (currentUser.isAdmin) " · Administrador" else ""}",
                            value = "${formatNc(currentUser.balance)} NC",
                            valuePill = true,
                            showDivider = true,
                            onClick = onOpenAccount,
                        )
                        SettingRow(
                            icon = LucideIcons.Star,
                            iconTint = Palette.Gold,
                            label = "Recompensas diarias y misiones",
                            description = "Racha actual: ${currentUser.streakDays} día${if (currentUser.streakDays == 1) "" else "s"}",
                            value = if (currentUser.canClaimDaily) "Reclamar" else "Al día",
                            showDivider = currentUser.isAdmin,
                            onClick = onOpenRewards,
                        )
                        if (currentUser.isAdmin) {
                            SettingRow(
                                icon = LucideIcons.Settings,
                                iconTint = Palette.Accent,
                                label = "Panel de administración",
                                description = "Usuarios, monedas, precios, misiones y regalos",
                                value = "Admin",
                                valuePill = true,
                                showDivider = true,
                                onClick = onOpenAdmin,
                            )
                        }
                        SettingRow(
                            icon = LucideIcons.UserRoundX,
                            iconTint = Palette.Danger,
                            label = "Cerrar sesión",
                            description = "Salir de tu cuenta en este dispositivo",
                            value = null,
                            destructive = true,
                            showDivider = false,
                            onClick = {
                                scope.launch {
                                    NexCutEconomy.logout()
                                    onCleared("Sesión cerrada")
                                }
                            },
                        )
                    }
                }

                SectionHeader("Editor")
                SettingsCard {
                    ToggleSettingRow(
                        icon = LucideIcons.Link2,
                        label = "Enlace de elementos",
                        description = "Los textos, audios y capas siguen al clip principal al moverlo",
                        checked = linkageOn,
                        showDivider = false,
                        onToggle = {
                            val next = !linkageOn
                            linkageOn = next
                            prefs.edit().putBoolean("linkage", next).apply()
                            runCatching { com.veyrion.nexcut.core.setLinkage(next) }
                            onCleared(if (next) "Enlace activado" else "Enlace desactivado")
                        },
                    )
                }

                SectionHeader("Almacenamiento")
                SettingsCard {
                    SettingRow(
                        icon = LucideIcons.Trash2,
                        label = "Limpiar caché",
                        description = "Libera miniaturas y ondas temporales sin tocar tus proyectos",
                        value = cache?.let(::size) ?: "—",
                        showDivider = true,
                    ) { clearing = true }
                    SettingRow(
                        icon = LucideIcons.RotateCcw,
                        label = "Ver papelera",
                        description = "Proyectos eliminados durante los últimos 30 días",
                        value = if (trash.isEmpty()) "Vacía" else "${trash.size}",
                        showDivider = trash.isNotEmpty(),
                        onClick = onOpenTrash,
                    )
                    if (trash.isNotEmpty()) {
                        SettingRow(
                            icon = LucideIcons.Trash2,
                            iconTint = Palette.Danger,
                            label = "Vaciar papelera",
                            description = "Elimina definitivamente todos los elementos de la papelera",
                            value = size(trashBytes),
                            destructive = true,
                            showDivider = false,
                        ) { emptyingTrash = true }
                    }
                }

                SectionHeader("Información")
                SettingsCard {
                    SettingRow(
                        icon = LucideIcons.FileText,
                        label = "Licencia",
                        description = "NEXCUT Software License v1.0",
                        value = null,
                        showDivider = true,
                        onClick = onLicences,
                    )
                    SettingRow(
                        icon = LucideIcons.Info,
                        label = "Acerca de NexCut",
                        description = "Creado por Veyrion",
                        value = null,
                        showDivider = true,
                        onClick = onAbout,
                    )
                    SettingRow(
                        icon = LucideIcons.Sparkles,
                        iconTint = Palette.Gold,
                        label = "Versión",
                        description = "Compilación oficial actual",
                        value = version,
                        valuePill = true,
                        showDivider = false,
                        onClick = null,
                    )
                }
            }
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
            destructive = true,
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
private fun SettingsCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(Radii.Card)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.SurfaceCard)
            .border(0.75.dp, Palette.HairlineSubtle, shape),
    ) { content() }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title.uppercase(Locale.getDefault()),
        style = ink(11.5f, FontWeight.SemiBold, Palette.TextSecondary).copy(letterSpacing = 0.8.sp),
        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
    )
}

@Composable
private fun SummaryStat(icon: ImageVector, tint: Color, value: String, caption: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 84.dp)) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(icon, tint, size = 15.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(value, style = ink(16.5f, FontWeight.Bold, Color.White), maxLines = 1)
        Spacer(Modifier.height(1.dp))
        Text(
            caption,
            style = ink(10.5f, color = Palette.TextSecondary).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    label: String,
    description: String,
    checked: Boolean,
    showDivider: Boolean,
    onToggle: () -> Unit,
) {
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 560f),
        label = "toggle_knob",
    )
    Column(Modifier.fillMaxWidth().clickable(onClick = onToggle)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Palette.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(icon, Palette.Accent, size = 18.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(label, style = ink(14.5f, FontWeight.SemiBold, Color.White))
                Spacer(Modifier.height(2.dp))
                Text(description, style = ink(12f, color = Palette.TextSecondary))
            }
            Box(
                Modifier
                    .size(48.dp, 28.dp)
                    .clip(RoundedCornerShape(Radii.Pill))
                    .background(if (checked) Palette.Accent else Palette.CardPressed)
                    .border(0.75.dp, if (checked) Palette.Accent else Palette.HairlineStrong, RoundedCornerShape(Radii.Pill))
                    .padding(3.dp),
            ) {
                Box(
                    Modifier
                        .padding(start = knobOffset)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (checked) Palette.OnAccent else Color.White),
                )
            }
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().padding(start = 62.dp, end = 14.dp).height(0.75.dp).background(Palette.HairlineSubtle))
        }
    }
}

private fun appVersion(context: android.content.Context): String {
    val raw = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
        ?.takeIf { it.isNotBlank() } ?: "31.9.0-VN"
    return if (raw.startsWith("v", ignoreCase = true)) raw else "v$raw"
}

/** One categorized settings row with leading icon badge, description, value/pill, or chevron. */
@Composable
private fun SettingRow(
    icon: ImageVector,
    label: String,
    description: String? = null,
    value: String? = null,
    iconTint: Color = Palette.Text,
    destructive: Boolean = false,
    valuePill: Boolean = false,
    showDivider: Boolean = true,
    onClick: (() -> Unit)?,
) {
    Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (destructive) Palette.DangerSoft else Palette.Card),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(icon, iconTint, size = 18.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    label,
                    style = ink(14.5f, FontWeight.SemiBold, if (destructive) Palette.Danger else Color.White),
                )
                if (!description.isNullOrEmpty()) {
                    Spacer(Modifier.height(1.dp))
                    Text(description, style = ink(11.5f, color = Palette.TextSecondary), maxLines = 2)
                }
            }
            if (!value.isNullOrEmpty()) {
                Text(
                    value,
                    style = ink(
                        if (valuePill) 12f else 13f,
                        if (valuePill) FontWeight.SemiBold else FontWeight.Medium,
                        if (valuePill) Palette.Accent else Palette.TextSecondary,
                    ),
                    modifier = if (valuePill) {
                        Modifier
                            .clip(RoundedCornerShape(Radii.Chip))
                            .background(Palette.AccentSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    } else Modifier,
                )
            }
            if (onClick != null && value == null) {
                Glyph(LucideIcons.ChevronRight, Palette.TextTertiary, size = 18.dp)
            }
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().padding(start = 62.dp, end = 14.dp).height(0.75.dp).background(Palette.HairlineSubtle))
        }
    }
}

/** A responsive page over the tabs, with a circular back button and unified header. */
@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Home.Background).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val backSource = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(38.dp)
                    .pressScale(backSource, 0.92f)
                    .clip(CircleShape)
                    .background(Palette.SurfaceCard)
                    .border(0.75.dp, Palette.HairlineSubtle, CircleShape)
                    .clickable(interactionSource = backSource, indication = null, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(LucideIcons.ChevronLeft, Color.White, size = 20.dp, description = "Atrás")
            }
            Text(
                title,
                style = ink(17f, FontWeight.SemiBold, Color.White),
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.width(38.dp))
        }
        Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.HairlineSubtle))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.fillMaxSize().widthIn(max = 640.dp)) { content() }
        }
    }
}

/** About NexCut and its creator, Veyrion. */
@Composable
private fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember { appVersion(context) }
    Page("Acerca de NexCut", onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.padding(top = 8.dp)) {
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Palette.Black)
                        .border(1.dp, Palette.HairlineStrong, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = "NexCut",
                        modifier = Modifier.size(74.dp),
                    )
                }
                SantaHatMark(
                    modifier = Modifier.align(Alignment.TopEnd).size(28.dp, 22.dp),
                    tilt = 22f,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("NexCut", style = ink(26f, FontWeight.ExtraBold, Color.White).copy(letterSpacing = (-0.4).sp))
            Spacer(Modifier.height(6.dp))
            Text(
                version,
                style = ink(12.5f, FontWeight.SemiBold, Palette.Accent),
                modifier = Modifier
                    .clip(RoundedCornerShape(Radii.Pill))
                    .background(Palette.AccentSoft)
                    .border(0.75.dp, Palette.Accent.copy(alpha = 0.4f), RoundedCornerShape(Radii.Pill))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                "Editor de vídeo y foto que guarda y procesa tus proyectos directamente en tu teléfono, creado bajo la identidad de Veyrion.",
                style = ink(13.5f, color = Palette.TextSecondary).copy(
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 20.sp,
                ),
            )
            Spacer(Modifier.height(24.dp))
            SettingsCard {
                SettingRow(
                    icon = LucideIcons.Sparkles,
                    iconTint = Palette.Gold,
                    label = "Creador",
                    description = "VEYRION",
                    showDivider = true,
                    onClick = null,
                )
                SettingRow(
                    icon = LucideIcons.Info,
                    iconTint = Palette.Accent,
                    label = "Aplicación",
                    description = "NEXCUT para Android · $version",
                    showDivider = false,
                    onClick = null,
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "Copyright © 2026 VEYRION. All rights reserved.",
                style = ink(12f, color = Palette.TextTertiary).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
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

/** The app's license screen inside a sleek readable dark card. */
@Composable
private fun LicencesScreen(onBack: () -> Unit) {
    Page("Licencia", onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            val shape = RoundedCornerShape(Radii.Card)
            androidx.compose.foundation.text.selection.SelectionContainer {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Palette.SurfaceCard)
                        .border(0.75.dp, Palette.HairlineSubtle, shape)
                        .padding(18.dp),
                ) {
                    Text(
                        NEXCUT_LICENSE,
                        style = ink(13.2f, color = Color(0xFFE2E6EE)).copy(lineHeight = 20.sp),
                    )
                }
            }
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

/** A dimmed animated backdrop that closes what sits on it when tapped. */
@Composable
private fun Scrim(onDismiss: () -> Unit, alignment: Alignment, content: @Composable () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = alignment,
    ) {
        AnimatedVisibility(
            visibleState = shown,
            enter = if (alignment == Alignment.Center) {
                fadeIn(tween(180)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.93f)
            } else {
                slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180))
            },
            exit = if (alignment == Alignment.Center) {
                fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.95f)
            } else {
                slideOutVertically(tween(180)) { it } + fadeOut(tween(140))
            },
        ) {
            Box(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
                content()
            }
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

/** A trashed project's menu: restore it, or delete it permanently. */
@Composable
private fun TrashSheet(p: ProjectSummary, onDismiss: () -> Unit, onRestore: () -> Unit, onDelete: () -> Unit) {
    val cover = rememberCover(p)
    val sheetShape = RoundedCornerShape(topStart = Radii.Sheet, topEnd = Radii.Sheet)
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clip(sheetShape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineSubtle, sheetShape)
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
        ) {
            Box(
                Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp, bottom = 8.dp).size(38.dp, 4.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(Palette.Card)
                        .border(0.75.dp, Palette.HairlineSubtle, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cover != null) {
                        Image(cover.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Glyph(LucideIcons.Film, Palette.TextSecondary, size = 20.dp)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name.ifBlank { "Sin título" }, style = ink(15.5f, FontWeight.SemiBold, Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(size(p.sizeBytes), style = ink(12f, color = Palette.TextSecondary))
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(0.75.dp).background(Palette.HairlineSubtle))
            SheetRow(LucideIcons.RotateCcw, "Restaurar", onRestore)
            SheetRow(LucideIcons.Trash2, "Eliminar definitivamente", onDelete, destructive = true)
        }
    }
}

/** A project's menu: its cover and name at the top, then one card-row per action. */
@Composable
private fun ProjectSheet(p: ProjectSummary, onDismiss: () -> Unit, onRename: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    val cover = rememberCover(p)
    val sheetShape = RoundedCornerShape(topStart = Radii.Sheet, topEnd = Radii.Sheet)
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clip(sheetShape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineSubtle, sheetShape)
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
        ) {
            Box(
                Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp, bottom = 8.dp).size(38.dp, 4.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(Palette.Card)
                        .border(0.75.dp, Palette.HairlineSubtle, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cover != null) {
                        Image(cover.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Glyph(LucideIcons.Film, Palette.TextSecondary, size = 20.dp)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name.ifBlank { "Sin título" }, style = ink(15.5f, FontWeight.SemiBold, Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text("${size(p.sizeBytes)} · Actualizado ${ago(p.modifiedMs)}", style = ink(12f, color = Palette.TextSecondary))
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(0.75.dp).background(Palette.HairlineSubtle))
            SheetRow(LucideIcons.Pencil, "Renombrar", onRename)
            SheetRow(LucideIcons.Copy, "Duplicar", onDuplicate)
            SheetRow(LucideIcons.Trash2, "Eliminar", onDelete, destructive = true)
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, onClick: () -> Unit, destructive: Boolean = false) {
    val source = remember(label) { MutableInteractionSource() }
    val rowShape = RoundedCornerShape(Radii.Button)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .pressScale(source, 0.985f)
            .clip(rowShape)
            .background(if (destructive) Palette.DangerSoft else Color.Transparent)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (destructive) Palette.Danger.copy(alpha = 0.16f) else Palette.Card),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(icon, if (destructive) Palette.Danger else Color.White, size = 18.dp)
        }
        Spacer(Modifier.width(12.dp))
        Text(label, style = ink(15f, FontWeight.Medium, if (destructive) Palette.Danger else Color.White))
    }
}

/** Renaming, in a modern sheet over the keyboard with live character counter and Confirm button. */
@Composable
private fun RenameSheet(current: String, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(current, androidx.compose.ui.text.TextRange(current.length))) }
    val focus = remember { FocusRequester() }
    val sheetShape = RoundedCornerShape(topStart = Radii.Sheet, topEnd = Radii.Sheet)
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Scrim(onDismiss, Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clip(sheetShape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineSubtle, sheetShape)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp)
                .padding(top = 6.dp, bottom = 16.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                Text("Renombrar proyecto", style = ink(16f, FontWeight.Bold, Color.White))
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Palette.Card)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(LucideIcons.X, Color.White, size = 17.dp, description = "Cerrar")
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(Radii.Input))
                    .background(Palette.SurfaceCard)
                    .border(1.dp, Palette.Accent.copy(alpha = 0.5f), RoundedCornerShape(Radii.Input))
                    .padding(start = 14.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.copy(text = it.text.take(50)) },
                    singleLine = true,
                    textStyle = ink(15f, color = Color.White),
                    cursorBrush = SolidColor(Palette.Accent),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                )
                if (text.text.isNotEmpty()) {
                    Box(Modifier.size(32.dp).clickable { text = androidx.compose.ui.text.input.TextFieldValue("") }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(20.dp).clip(CircleShape).background(Palette.CardPressed), contentAlignment = Alignment.Center) {
                            Glyph(LucideIcons.X, Color.White, size = 12.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${text.text.length}/50",
                style = ink(11.5f, color = Palette.TextTertiary),
                modifier = Modifier.align(Alignment.End),
            )
            Spacer(Modifier.height(12.dp))
            val ok = text.text.isNotBlank()
            PrimaryButton(
                label = "Confirmar",
                enabled = ok,
                modifier = Modifier.fillMaxWidth(),
            ) { onDone(text.text.trim()) }
        }
    }
}

/** A modern centered confirmation dialog with Cancel and confirm buttons. */
@Composable
private fun HomeConfirm(
    text: String,
    confirm: String,
    destructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val dialogShape = RoundedCornerShape(Radii.Dialog)
    Scrim(onDismiss, Alignment.Center) {
        Column(
            Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clip(dialogShape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineStrong, dialogShape)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text,
                style = ink(15.5f, FontWeight.Medium, Color.White).copy(
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 22.sp,
                ),
            )
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancelar", Modifier.weight(1f), onClick = onDismiss)
                PrimaryButton(confirm, Modifier.weight(1f), destructive = destructive, onClick = onConfirm)
            }
        }
    }
}
