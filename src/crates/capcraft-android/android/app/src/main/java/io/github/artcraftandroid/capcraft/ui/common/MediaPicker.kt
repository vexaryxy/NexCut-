package io.github.artcraftandroid.capcraft.ui.common

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.artcraftandroid.capcraft.ui.Glyph
import io.github.artcraftandroid.capcraft.ui.LucideIcons
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Radii
import io.github.artcraftandroid.capcraft.ui.Type
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What a pick may hold. */
enum class MediaKinds { VIDEO, IMAGE, BOTH }

/**
 * An open request for media: what it may hold, one or many, and where the choice goes. With
 * [onCollage], a Collage tab sits beside the first, picking two to nine photos or videos for it.
 */
class MediaRequest(
    val kinds: MediaKinds,
    val multiple: Boolean,
    val onCancel: () -> Unit,
    val onPicked: (List<Uri>) -> Unit,
    val onCollage: ((List<Uri>) -> Unit)? = null,
)

/**
 * The app's own media picker, drawn over everything while a request is open: the phone's videos
 * and photos in a grid, newest first, by album. Without leave to read them it hands over to the
 * system's picker instead.
 */
object MediaPick {
    var request by mutableStateOf<MediaRequest?>(null)

    /** The project open in the editor, whose media the picker marks as already brought in. */
    var project: String? = null

    fun open(
        kinds: MediaKinds,
        multiple: Boolean,
        onCancel: () -> Unit = {},
        onCollage: ((List<Uri>) -> Unit)? = null,
        onPicked: (List<Uri>) -> Unit,
    ) {
        request = MediaRequest(kinds, multiple, onCancel, onPicked, onCollage)
    }
}

/** A video or picture on the phone. */
private class Item(val uri: Uri, val video: Boolean, val durationMs: Long, val bucketId: Long, val bucket: String)

/** An album: its id (null for all of them), name, how many it holds, and its newest item. */
private class Album(val id: Long?, val name: String, val count: Int, val cover: Item)

private val thumbs = object : LruCache<String, Bitmap>(
    ((Runtime.getRuntime().maxMemory() / 10L).coerceIn(12L * 1024 * 1024, 40L * 1024 * 1024)).toInt(),
) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

/** The leave the picker needs: all media, or (Android 14 on) the user's own choice of it. */
private fun permissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun canRead(context: Context): Boolean = permissions().any {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
}

/**
 * Whether the user let the app see only the photos and videos they chose (Android 14 on): the grid
 * then holds those alone, the ones picked for earlier projects, until they choose more.
 */
private fun limited(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 34) return false
    fun granted(permission: String) = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    return granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) &&
        !granted(Manifest.permission.READ_MEDIA_VIDEO) && !granted(Manifest.permission.READ_MEDIA_IMAGES)
}

/** The phone's videos and pictures, newest first. */
private fun loadMedia(context: Context): List<Item> {
    val out = ArrayList<Item>()
    val projection = arrayOf(
        MediaStore.Files.FileColumns._ID,
        MediaStore.Files.FileColumns.MEDIA_TYPE,
        MediaStore.MediaColumns.DURATION,
        MediaStore.MediaColumns.BUCKET_ID,
        MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
    )
    val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
    val args = arrayOf(
        MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
        MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString(),
    )
    context.contentResolver.query(
        MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL),
        projection,
        selection,
        args,
        "${MediaStore.MediaColumns.DATE_ADDED} DESC",
    )?.use { c ->
        val id = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
        val type = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
        val duration = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
        val bucketId = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID)
        val bucket = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
        while (c.moveToNext()) {
            val video = c.getInt(type) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
            val base = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            out.add(
                Item(
                    ContentUris.withAppendedId(base, c.getLong(id)),
                    video,
                    if (c.isNull(duration)) 0L else c.getLong(duration),
                    c.getLong(bucketId),
                    c.getString(bucket) ?: "",
                ),
            )
        }
    }
    return out
}

/** A length as the reference shows it on a tile: minutes and seconds, a part second counted whole. */
private fun clock(ms: Long): String {
    val s = (ms + 999) / 1000
    return "%02d:%02d".format(s / 60, s % 60)
}

/** Hosts the picker over the app; put once at the root. */
@Composable
fun MediaPickerHost() {
    val req = MediaPick.request ?: return
    val context = LocalContext.current
    var allowed by remember(req) { mutableStateOf(canRead(context)) }
    fun finish(uris: List<Uri>) {
        MediaPick.request = null
        if (uris.isEmpty()) req.onCancel() else req.onPicked(uris)
    }
    val many = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { finish(it) }
    val one = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { finish(listOfNotNull(it)) }
    val systemPicker: () -> Unit = {
        val type = when (req.kinds) {
            MediaKinds.VIDEO -> ActivityResultContracts.PickVisualMedia.VideoOnly
            MediaKinds.IMAGE -> ActivityResultContracts.PickVisualMedia.ImageOnly
            MediaKinds.BOTH -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
        }
        if (req.multiple) many.launch(PickVisualMediaRequest(type)) else one.launch(PickVisualMediaRequest(type))
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        allowed = canRead(context)
        if (!allowed) systemPicker()
    }
    LaunchedEffect(req) { if (!allowed) ask.launch(permissions()) }
    if (allowed) {
        MediaPickerPage(req, onClose = { finish(emptyList()) }, onDone = ::finish) { uris ->
            MediaPick.request = null
            req.onCollage?.invoke(uris)
        }
    }
}

/**
 * The picker's page: an album menu and Videos and Photos tabs over a grid of the phone's media,
 * newest first. A tap on a tile's ring chooses it (numbered in the order chosen), and anywhere
 * else on it opens it large; the chosen line up in a tray over Add. A pick of one closes on the
 * first choice.
 */
@Composable
private fun MediaPickerPage(req: MediaRequest, onClose: () -> Unit, onDone: (List<Uri>) -> Unit, onCollage: (List<Uri>) -> Unit) {
    val context = LocalContext.current
    val tabs = when (req.kinds) {
        MediaKinds.VIDEO -> listOf("Vídeos")
        MediaKinds.IMAGE -> listOf("Fotos")
        MediaKinds.BOTH -> listOf("Vídeos", "Fotos")
    } + listOfNotNull("Collage".takeIf { req.onCollage != null })
    var tab by remember { mutableIntStateOf(0) }
    var album by remember { mutableStateOf<Long?>(null) }
    var albums by remember { mutableStateOf(false) }
    // read again once the user has chosen more of their media, or let the app see all of it
    var reads by remember { mutableIntStateOf(0) }
    var partial by remember { mutableStateOf(limited(context)) }
    val more = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        partial = limited(context)
        reads++
    }
    val all by produceState<List<Item>?>(null, reads) { value = withContext(Dispatchers.IO) { runCatching { loadMedia(context) }.getOrDefault(emptyList()) } }
    val chosen = remember { mutableStateListOf<Item>() }
    // what the open project holds already, marked on its tiles
    val imported = remember { MediaPick.project?.let { io.github.artcraftandroid.capcraft.engine.Media.imported(it) }.orEmpty() }
    // a tile opened large, before it is chosen
    var previewing by remember { mutableStateOf<Item?>(null) }
    BackHandler { if (albums) albums = false else onClose() }
    val videos = tabs[tab] == "Vídeos"
    // the Collage tab shows photos and videos together, and picks several
    val collage = tabs[tab] == "Collage"
    val multiple = req.multiple || collage
    val shown = all.orEmpty().filter { (collage || it.video == videos) && (album == null || it.bucketId == album) }

    val entered = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = entered,
        enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(180)) { it / 12 } + fadeOut(tween(150)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Palette.SurfaceDark)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar with circular close button and sleek album dropdown pill
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val closeSource = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(38.dp)
                        .pressScale(closeSource, 0.92f)
                        .clip(CircleShape)
                        .background(Palette.SurfaceCard)
                        .border(0.75.dp, Palette.HairlineSubtle, CircleShape)
                        .clickable(interactionSource = closeSource, indication = null, onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(LucideIcons.X, Color.White, size = 19.dp, description = "Cerrar")
                }
                Spacer(Modifier.width(12.dp))
                val albumSource = remember { MutableInteractionSource() }
                Row(
                    Modifier
                        .pressScale(albumSource, 0.96f)
                        .clip(RoundedCornerShape(Radii.Pill))
                        .background(Palette.SurfaceCard)
                        .border(0.75.dp, if (albums) Palette.Accent.copy(alpha = 0.55f) else Palette.HairlineSubtle, RoundedCornerShape(Radii.Pill))
                        .clickable(interactionSource = albumSource, indication = null) { albums = !albums }
                        .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val name = album?.let { id -> all?.firstOrNull { it.bucketId == id }?.bucket } ?: "Álbumes"
                    Text(name, style = Type.BodyStrong.copy(color = Color.White, fontSize = 14.sp), maxLines = 1)
                    Spacer(Modifier.width(6.dp))
                    Glyph(
                        if (albums) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                        if (albums) Palette.Accent else Palette.TextSecondary,
                        size = 16.dp,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (shown.isNotEmpty() && !albums) {
                    Text(
                        "${shown.size}",
                        style = Type.Caption.copy(color = Palette.TextSecondary, fontWeight = FontWeight.Medium),
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radii.Chip))
                            .background(Palette.SurfaceCard)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
            Divider()
            // Modern segmented tab bar
            Row(Modifier.fillMaxWidth().height(46.dp).background(Palette.SurfaceDark)) {
                tabs.forEachIndexed { i, t ->
                    val active = i == tab
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable {
                                if (tab != i) chosen.clear()
                                tab = i
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            t,
                            style = Type.Body.copy(
                                color = if (active) Palette.Accent else Palette.TextSecondary,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 14.5.sp,
                            ),
                        )
                        if (active) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .width(44.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Palette.Accent),
                            )
                        }
                    }
                }
            }
            Divider()
            if (partial) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(Radii.Tile))
                        .background(Palette.SurfaceCard)
                        .border(0.75.dp, Palette.HairlineSubtle, RoundedCornerShape(Radii.Tile))
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Glyph(LucideIcons.Info, Palette.Accent, size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "NexCut solo ve los archivos que elegiste",
                        style = Type.Small.copy(color = Palette.TextSecondary, fontSize = 12.sp),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "Gestionar",
                        style = Type.Small.copy(color = Palette.Accent, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { more.launch(permissions()) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when {
                    all == null -> CircularProgressIndicator(
                        color = Palette.Accent,
                        modifier = Modifier.align(Alignment.Center).size(30.dp),
                        strokeWidth = 2.5.dp,
                    )
                    shown.isEmpty() -> Column(
                        Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Palette.SurfaceCard)
                                .border(0.75.dp, Palette.HairlineSubtle, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Glyph(if (videos) LucideIcons.Film else LucideIcons.Image, Palette.TextSecondary, size = 24.dp)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (videos) "No hay vídeos disponibles" else "No hay fotos disponibles",
                            style = Type.Small.copy(color = Palette.TextSecondary),
                        )
                    }
                    else -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(98.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(shown, key = { it.uri.toString() }) { item ->
                            val place = chosen.indexOf(item)
                            Tile(
                                item = item,
                                place = place,
                                imported = item.uri.toString() in imported,
                                onOpen = { previewing = item },
                                onPick = {
                                    when {
                                        !multiple -> onDone(listOf(item.uri))
                                        place >= 0 -> chosen.remove(item)
                                        chosen.size < (if (collage) 9 else 50) -> chosen.add(item)
                                    }
                                },
                            )
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = albums,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { -it / 10 },
                    exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 10 },
                ) {
                    AlbumList(all.orEmpty().filter { collage || it.video == videos }, album) { id ->
                        album = id
                        albums = false
                    }
                }
            }
            if (multiple) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Palette.SurfaceElevated),
                ) {
                    Divider()
                    if (chosen.isNotEmpty()) {
                        LazyRow(
                            Modifier.fillMaxWidth().height(80.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(chosen.toList(), key = { it.uri.toString() }) { item ->
                                Box(Modifier.size(58.dp)) {
                                    Thumb(
                                        item,
                                        Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.75.dp, Palette.HairlineStrong, RoundedCornerShape(8.dp)),
                                    )
                                    if (item.video) {
                                        Text(
                                            clock(item.durationMs),
                                            style = shadowed(10),
                                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xE6000000))
                                            .border(0.75.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                            .clickable { chosen.remove(item) },
                                        contentAlignment = Alignment.Center,
                                    ) { Glyph(LucideIcons.X, Color.White, size = 10.dp, description = "Quitar") }
                                }
                            }
                        }
                        Divider()
                    }
                    Row(
                        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val hintText = when {
                            collage -> "Elige de 2 a 9 (${chosen.size})"
                            chosen.isNotEmpty() -> "${chosen.size} seleccionado${if (chosen.size == 1) "" else "s"}"
                            else -> "Toca un archivo para seleccionarlo"
                        }
                        Text(
                            hintText,
                            style = Type.Small.copy(color = Palette.TextSecondary, fontSize = 12.5.sp),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(12.dp))
                        val ready = if (collage) chosen.size >= 2 else chosen.isNotEmpty()
                        PrimaryButton(
                            label = if (ready) "Añadir (${chosen.size})" else "Añadir",
                            enabled = ready,
                            modifier = Modifier.height(40.dp),
                        ) {
                            if (collage) onCollage(chosen.map { it.uri }) else onDone(chosen.map { it.uri })
                        }
                    }
                }
            }
        }
    }
    previewing?.let { item ->
        val place = chosen.indexOf(item)
        MediaPreview(
            item, place, multiple,
            onClose = { previewing = null },
            onPick = { if (place >= 0) chosen.remove(item) else if (chosen.size < 50) chosen.add(item) },
            onAdd = {
                previewing = null
                if (!multiple) {
                    onDone(listOf(item.uri))
                } else {
                    if (place < 0 && chosen.size < (if (collage) 9 else 50)) chosen.add(item)
                    if (!collage) onDone(chosen.map { it.uri }) else if (chosen.size >= 2) onCollage(chosen.map { it.uri })
                }
            },
        )
    }
}

private fun shadowed(size: Int) = Type.Small.copy(
    color = Color.White,
    fontSize = size.sp,
    shadow = Shadow(Color(0x99000000), blurRadius = 3f),
)

/**
 * One tile: the picture, its length for a video, and a ring that fills with its number when chosen.
 * The ring chooses it; anywhere else opens it large first, as the reference's picker does.
 */
@Composable
private fun Tile(item: Item, place: Int, imported: Boolean, onOpen: () -> Unit, onPick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .border(
                width = if (place >= 0) 2.dp else 0.5.dp,
                color = if (place >= 0) Palette.Accent else Palette.HairlineSubtle,
                shape = shape,
            )
            .clickable(onClick = onOpen),
    ) {
        Thumb(item, Modifier.fillMaxSize())
        if (place >= 0) Box(Modifier.fillMaxSize().background(Color(0x5500CAE0)))
        if (imported) {
            Text(
                "Importado",
                style = Type.Tiny.copy(color = Color.White, fontWeight = FontWeight.Medium),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xBA000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
        if (item.video) {
            Text(
                clock(item.durationMs),
                style = shadowed(11).copy(fontWeight = FontWeight.Medium),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0x9E000000))
                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
            )
        }
        // Selection ring with comfortable touch target
        Box(
            Modifier.align(Alignment.TopEnd).size(40.dp).clickable(onClick = onPick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .then(
                        if (place >= 0) Modifier.background(Palette.Accent)
                        else Modifier.background(Color(0x55000000)).border(1.5.dp, Color.White, CircleShape),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (place >= 0) {
                    Text(
                        "${place + 1}",
                        style = Type.Small.copy(color = Palette.OnAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

/**
 * A picture or video of the phone's, large over the picker: a photo shown whole, a video playing
 * (the media volume is the phone's). The ring at the top chooses it, Add takes what is chosen.
 */
@Composable
private fun MediaPreview(item: Item, place: Int, multiple: Boolean, onClose: () -> Unit, onPick: () -> Unit, onAdd: () -> Unit) {
    val context = LocalContext.current
    androidx.activity.compose.BackHandler(onBack = onClose)
    val picture by produceState<android.graphics.Bitmap?>(null, item.uri) {
        value = withContext(Dispatchers.IO) { runCatching { context.contentResolver.loadThumbnail(item.uri, Size(1080, 1920), null) }.getOrNull() }
    }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
        if (item.video) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    android.widget.VideoView(ctx).apply {
                        setVideoURI(item.uri)
                        setOnPreparedListener { player -> player.isLooping = true; start() }
                    }
                },
                onRelease = { it.stopPlayback() },
                modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
            )
        } else {
            picture?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000))
                    .border(0.75.dp, Palette.HairlineStrong, CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(LucideIcons.ChevronLeft, Color.White, size = 22.dp, description = "Atrás")
            }
            Spacer(Modifier.weight(1f))
            if (multiple) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x88000000))
                        .clickable(onClick = onPick),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .then(
                                if (place >= 0) Modifier.background(Palette.Accent)
                                else Modifier.border(1.5.dp, Color.White, CircleShape),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (place >= 0) {
                            Text(
                                "${place + 1}",
                                style = Type.Small.copy(color = Palette.OnAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }
        PrimaryButton(
            label = "Añadir",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
                .height(42.dp),
            onClick = onAdd,
        )
    }
}

/** A thumbnail from the phone's media store, kept in memory once made. */
@Composable
private fun Thumb(item: Item, modifier: Modifier) {
    val context = LocalContext.current
    val key = item.uri.toString()
    val picture by produceState(thumbs.get(key), key) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.loadThumbnail(item.uri, Size(240, 240), null) }.getOrNull()?.also { thumbs.put(key, it) }
            }
        }
    }
    Box(modifier.background(Palette.SurfaceCard)) {
        picture?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

/** The albums of [items], all of them first, styled as modern dark cards over the grid. */
@Composable
private fun AlbumList(items: List<Item>, current: Long?, onChoose: (Long?) -> Unit) {
    val list = remember(items) {
        val groups = items.groupBy { it.bucketId }
        buildList {
            items.firstOrNull()?.let { add(Album(null, "Recientes", items.size, it)) }
            groups.forEach { (id, group) -> add(Album(id, group.first().bucket.ifEmpty { "Otros" }, group.size, group.first())) }
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().background(Palette.SurfaceDark),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(list, key = { it.id ?: -1L }) { a ->
            val selected = a.id == current
            val shape = RoundedCornerShape(Radii.Card)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (selected) Palette.AccentSoft else Palette.SurfaceCard)
                    .border(
                        0.75.dp,
                        if (selected) Palette.Accent.copy(alpha = 0.5f) else Palette.HairlineSubtle,
                        shape,
                    )
                    .clickable { onChoose(a.id) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Thumb(a.cover, Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        a.name,
                        style = Type.BodyStrong.copy(color = if (selected) Palette.Accent else Color.White),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("${a.count} elemento${if (a.count == 1) "" else "s"}", style = Type.Small)
                }
                if (selected) {
                    Glyph(LucideIcons.Check, Palette.Accent, size = 18.dp)
                } else {
                    Glyph(LucideIcons.ChevronRight, Palette.TextTertiary, size = 18.dp)
                }
            }
        }
    }
}
