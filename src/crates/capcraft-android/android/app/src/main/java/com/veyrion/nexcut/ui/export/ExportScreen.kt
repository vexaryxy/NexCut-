package com.veyrion.nexcut.ui.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyrion.nexcut.core.ExportListener
import com.veyrion.nexcut.core.ExportSettings
import com.veyrion.nexcut.core.GifSettings
import com.veyrion.nexcut.core.Motion
import com.veyrion.nexcut.core.cancelExport
import com.veyrion.nexcut.core.exportPath
import com.veyrion.nexcut.core.exportSize
import com.veyrion.nexcut.core.startExport
import com.veyrion.nexcut.core.startGifExport
import com.veyrion.nexcut.engine.ExportService
import com.veyrion.nexcut.engine.Threads
import com.veyrion.nexcut.engine.intoBitmap
import com.veyrion.nexcut.engine.userMessage
import com.veyrion.nexcut.ui.Glyph
import com.veyrion.nexcut.ui.LucideIcons
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Radii
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.common.PrimaryButton
import com.veyrion.nexcut.ui.common.SecondaryButton
import com.veyrion.nexcut.ui.common.pressScale
import com.veyrion.nexcut.ui.editor.EditorViewModel
import com.veyrion.nexcut.ui.editor.exportKbps
import com.veyrion.nexcut.ui.editor.exportResolutionOf
import com.veyrion.nexcut.ui.editor.resolutionLabel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface Stage {
    data class Running(val fraction: Float) : Stage
    data class Done(val uri: Uri?) : Stage
    data class Failed(val message: String) : Stage
}

/**
 * Exporting: the cover with the progress around it while the engine writes the file, then the
 * finished video saved to the phone's Movies folder, with sharing.
 */
@Composable
fun ExportScreen(vm: EditorViewModel, onClose: () -> Unit, onHome: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf<Stage>(Stage.Running(0f)) }
    var cover by remember { mutableStateOf<Bitmap?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    // a new try after a failure starts the export again
    var attempt by remember { mutableIntStateOf(0) }
    // the notification an export in the background shows its progress in; asked for once
    val notify = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) {}

    BackHandler {
        if (stage is Stage.Running) {
            runCatching { cancelExport() }
        }
        onClose()
    }

    LaunchedEffect(attempt) {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            runCatching { notify.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
        }
        val s = vm.session ?: return@LaunchedEffect
        val t = vm.timeline ?: return@LaunchedEffect
        if (vm.exportPhoto) {
            // a photo: the frame under the playhead at the chosen size, saved straight to Pictures
            val size = exportSize(t.width, t.height, exportResolutionOf(vm).toUInt())
            val at = vm.playhead.coerceIn(0, (t.durationUs - 1).coerceAtLeast(0))
            val picture = withContext(Threads.preview) {
                runCatching { s.frame(at, size[0], size[1], Motion.STILL).intoBitmap(null) }.getOrNull()
            }
            cover = picture
            val uri = picture?.let { withContext(Dispatchers.IO) { publishPhoto(context, it) } }
            if (uri != null) {
                com.veyrion.nexcut.account.NexCutEconomy.chargeTool(
                    priceKey = "export:photo",
                    chargeKey = "export:photo:$uri",
                    label = "Guardar foto",
                )
            }
            stage = if (uri != null) Stage.Done(uri) else Stage.Failed("No se pudo guardar la foto.")
            return@LaunchedEffect
        }
        cover = withContext(Threads.preview) {
            runCatching {
                val w = 360
                val h = (w * t.height.toFloat() / t.width.toFloat()).roundToInt() / 2 * 2
                s.frame(0, w.toUInt(), h.coerceAtLeast(2).toUInt(), Motion.STILL).intoBitmap(null)
            }.getOrNull()
        }
        val short = min(t.width.toInt(), t.height.toInt())
        val res = exportResolutionOf(vm)
        val size = exportSize(t.width, t.height, res.toUInt())
        val kbps = exportKbps(vm, size[0].toInt(), size[1].toInt())
        val gif = vm.exportGif
        val name = "NexCut_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + if (gif) ".gif" else ".mp4"
        val out = withContext(Threads.commands) { exportPath(name) }
        val appContext = context.applicationContext
        val listener = object : ExportListener {
            override fun onProgress(fraction: Float) {
                ExportService.progress(appContext, fraction)
                scope.launch(Dispatchers.Main) { progress = fraction }
            }

            override fun onDone(path: String) {
                scope.launch {
                    val file = File(path)
                    val uri = withContext(Dispatchers.IO) { if (gif) publishGif(appContext, file) else publish(appContext, file) }
                    val priceKey = com.veyrion.nexcut.account.NexCutEconomy.exportPriceKey(isGif = gif, isPhoto = false, resolution = res)
                    val label = if (gif) "Exportar GIF" else "Exportar vídeo ${resolutionLabel(res)}"
                    com.veyrion.nexcut.account.NexCutEconomy.chargeTool(
                        priceKey = priceKey,
                        chargeKey = "export:${file.name}",
                        label = label,
                    )
                    com.veyrion.nexcut.account.NexCutEconomy.trackAction("video_exported", file.name, eventId = file.name)
                    ExportService.finish(appContext, if (gif) "Guardado en Imágenes" else "Guardado en tu dispositivo")
                    stage = Stage.Done(uri)
                }
            }

            override fun onFailed(message: String, cancelled: Boolean) {
                ExportService.finish(appContext, if (cancelled) null else "Error al exportar")
                scope.launch(Dispatchers.Main) {
                    if (cancelled) onClose() else stage = Stage.Failed(message)
                }
            }
        }
        // the app may go to the background now: the service keeps it going
        ExportService.start(appContext)
        val started = withContext(Threads.commands) {
            runCatching {
                if (gif) {
                    startGifExport(s, GifSettings(out, vm.gifSize.toUInt(), vm.gifFps.toUInt()), listener)
                } else {
                    startExport(
                        s,
                        ExportSettings(res.toUInt(), vm.exportFps.toUInt(), kbps.toUInt(), false, out),
                        listener,
                    )
                }
            }
        }
        started.onFailure {
            ExportService.finish(appContext, null)
            stage = Stage.Failed(it.userMessage)
        }
    }

    // keep the screen on while exporting
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(stage is Stage.Running) {
        view.keepScreenOn = stage is Stage.Running
        onDispose { view.keepScreenOn = false }
    }

    // the page takes its colour from the video, deepening to pure black at the foot
    val tone = remember(cover) {
        cover?.let { c ->
            val one = android.graphics.Bitmap.createScaledBitmap(c, 1, 1, true).getPixel(0, 0)
            Color(
                android.graphics.Color.red(one) / 255f * 0.36f,
                android.graphics.Color.green(one) / 255f * 0.36f,
                android.graphics.Color.blue(one) / 255f * 0.36f,
            )
        } ?: Color(0xFF13161C)
    }
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "export_progress",
    )
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(tone, Palette.SurfaceDark, Palette.Black)))
            .statusBarsPadding().navigationBarsPadding()
            .clickable(enabled = false) {},
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.fillMaxSize().widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
                        .background(Color(0x6612141A))
                        .border(0.75.dp, Palette.HairlineSubtle, CircleShape)
                        .clickable(interactionSource = closeSource, indication = null) {
                            if (stage is Stage.Running) runCatching { cancelExport() }
                            onClose()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(
                        if (stage is Stage.Done) LucideIcons.ChevronLeft else LucideIcons.X,
                        Palette.Text,
                        size = 20.dp,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (stage is Stage.Done) {
                    val doneSource = remember { MutableInteractionSource() }
                    val doneShape = RoundedCornerShape(Radii.Pill)
                    Box(
                        Modifier
                            .pressScale(doneSource, 0.95f)
                            .clip(doneShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFF2D479), Color(0xFFD8B454), Color(0xFFB89130)),
                                ),
                            )
                            .border(0.6.dp, Color(0xFFFFF3C4).copy(alpha = 0.55f), doneShape)
                            .clickable(interactionSource = doneSource, indication = null, onClick = onHome)
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Listo",
                            style = Type.BodyStrong.copy(color = Palette.OnAccent, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(18.dp))
                val b = cover
                val t = vm.timeline
                val aspect = if (t != null && t.height > 0u) t.width.toFloat() / t.height.toFloat() else 9f / 16f
                val previewShape = RoundedCornerShape(16.dp)
                Box(
                    Modifier
                        .height(300.dp)
                        .aspectRatio(aspect.coerceIn(0.4f, 2.2f))
                        .clip(previewShape)
                        .background(Palette.Black)
                        .border(0.75.dp, Palette.HairlineStrong, previewShape),
                    contentAlignment = Alignment.Center,
                ) {
                    val st = stage
                    if (st is Stage.Done && st.uri != null && !vm.exportGif && !vm.exportPhoto) {
                        // the finished video, playing quietly in place of the cover
                        androidx.compose.ui.viewinterop.AndroidView(
                            factory = { ctx ->
                                android.widget.VideoView(ctx).apply {
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        mp.setVolume(0f, 0f)
                                        start()
                                    }
                                    setVideoURI(st.uri)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (b != null) {
                        Image(b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    if (stage is Stage.Running) {
                        // Animated circular champagne-gold progress ring over the dimmed cover
                        Box(Modifier.fillMaxSize().background(Color(0xB5060608)), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val strokeW = 5.5.dp.toPx()
                                    val inset = strokeW / 2f + 2.dp.toPx()
                                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                    drawArc(
                                        color = Color(0x33D8B454),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            listOf(Color(0xFFB89130), Palette.Accent, Palette.Gold, Color(0xFFFFF3C4), Color(0xFFB89130)),
                                        ),
                                        startAngle = -90f,
                                        sweepAngle = (smoothProgress * 360f).coerceAtLeast(2f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "${(smoothProgress * 100).roundToInt()}%",
                                        style = Type.Display.copy(color = Palette.Gold, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold),
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "EXPORTANDO",
                                        style = Type.Tiny.copy(color = Palette.DockText.copy(alpha = 0.78f), fontSize = 9.sp, letterSpacing = 1.6.sp),
                                    )
                                }
                            }
                        }
                        Box(
                            Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color(0x33D8B454)),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(smoothProgress)
                                    .height(3.dp)
                                    .background(Brush.horizontalGradient(listOf(Palette.Accent, Palette.Gold))),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                AnimatedContent(
                    targetState = stage,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 6 })
                            .togetherWith(fadeOut(tween(140)))
                    },
                    contentKey = { it::class },
                    label = "export_stage",
                ) { st ->
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when (st) {
                            is Stage.Running -> {
                                val tipShape = RoundedCornerShape(Radii.Card)
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(tipShape)
                                        .background(Palette.SurfaceCard)
                                        .border(0.75.dp, Palette.HairlineSubtle, tipShape)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Palette.AccentSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Glyph(LucideIcons.Lightbulb, Palette.Accent, size = 16.dp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        "Puedes salir de NexCut mientras se guarda el vídeo",
                                        style = Type.Small.copy(color = Palette.TextSecondary, lineHeight = 18.sp),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            is Stage.Done -> {
                                Row(
                                    Modifier
                                        .clip(RoundedCornerShape(Radii.Pill))
                                        .background(Palette.AccentSoft)
                                        .border(0.75.dp, Palette.Accent.copy(alpha = 0.35f), RoundedCornerShape(Radii.Pill))
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Glyph(LucideIcons.CircleCheck, Palette.Accent, size = 18.dp)
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        if (vm.exportGif || vm.exportPhoto) "Guardado en Imágenes" else "Guardado en tu dispositivo",
                                        style = Type.BodyStrong.copy(fontSize = 14.5.sp),
                                    )
                                }
                                Spacer(Modifier.height(26.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                                    val sharePrice = com.veyrion.nexcut.account.NexCutEconomy.priceOf("export:share")
                                    ShareTarget(LucideIcons.Share2, "Compartir ($sharePrice NC)") {
                                        st.uri?.let { uri ->
                                            com.veyrion.nexcut.account.NexCutEconomy.chargeAndRun(
                                                priceKey = "export:share",
                                                chargeKey = "share:$uri",
                                                label = "Compartir exportación",
                                            ) {
                                                share(context, uri)
                                            }
                                        }
                                    }
                                    ShareTarget(LucideIcons.ExternalLink, "Abrir") { st.uri?.let { open(context, it, vm.exportGif, vm.exportPhoto) } }
                                }
                            }
                            is Stage.Failed -> {
                                val errShape = RoundedCornerShape(Radii.Card)
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(errShape)
                                        .background(Palette.SurfaceCard)
                                        .border(0.75.dp, Palette.Danger.copy(alpha = 0.28f), errShape)
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Palette.DangerSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Glyph(LucideIcons.X, Palette.Danger, size = 20.dp)
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text("Error al exportar", style = Type.Title)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        st.message,
                                        style = Type.Small.copy(textAlign = TextAlign.Center, lineHeight = 18.sp),
                                    )
                                    Spacer(Modifier.height(18.dp))
                                    PrimaryButton(
                                        label = "Reintentar",
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            progress = 0f
                                            stage = Stage.Running(0f)
                                            attempt++
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (stage is Stage.Done) {
                SecondaryButton(
                    label = "Nuevo proyecto",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp).fillMaxWidth(),
                    onClick = onHome,
                )
            }
        }
    }
}

/** One way to send the finished video on: a round bordered button and its name under it. */
@Composable
private fun ShareTarget(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Column(
        Modifier
            .pressScale(source, 0.93f)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Palette.SurfaceElevated)
                .border(0.75.dp, Palette.HairlineStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(icon, Palette.Gold, size = 21.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = Type.Small.copy(color = Palette.DockText, fontWeight = FontWeight.Medium))
    }
}

/** Opens the saved file in whatever app the phone shows videos or pictures with. */
private fun open(context: Context, uri: Uri, gif: Boolean, photo: Boolean = false) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri, if (photo) "image/jpeg" else if (gif) "image/gif" else "video/mp4")
                .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** Saves a still as a JPEG in Pictures/NexCut. */
private fun publishPhoto(context: Context, picture: Bitmap): Uri? = runCatching {
    val name = "NexCut_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NexCut")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
        ?: return@runCatching null
    resolver.openOutputStream(uri)?.use { out -> picture.compress(Bitmap.CompressFormat.JPEG, 95, out) }
    values.clear()
    values.put(MediaStore.Images.Media.IS_PENDING, 0)
    resolver.update(uri, values, null, null)
    uri
}.getOrNull()

/** Copies a finished GIF into Pictures/NexCut and deletes the cache copy. */
private fun publishGif(context: Context, file: File): Uri? = runCatching {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/gif")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NexCut")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
        ?: return@runCatching null
    resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out, 1 shl 16) } }
    values.clear()
    values.put(MediaStore.Images.Media.IS_PENDING, 0)
    resolver.update(uri, values, null, null)
    file.delete()
    uri
}.getOrNull()

/** Copies the finished file into Movies/NexCut and deletes the cache copy. */
private fun publish(context: Context, file: File): Uri? = runCatching {
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/NexCut")
        put(MediaStore.Video.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
        ?: return@runCatching null
    resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out, 1 shl 16) } }
    values.clear()
    values.put(MediaStore.Video.Media.IS_PENDING, 0)
    resolver.update(uri, values, null, null)
    file.delete()
    uri
}.getOrNull()

private fun share(context: Context, uri: Uri) {
    com.veyrion.nexcut.account.NexCutEconomy.trackAction("project_shared", uri.lastPathSegment, eventId = uri.toString())
    val send = Intent(Intent.ACTION_SEND).apply {
        type = context.contentResolver.getType(uri) ?: "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, null))
}
