package com.veyrion.nexcut.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyrion.nexcut.core.exportSize
import com.veyrion.nexcut.core.suggestedBitrateKbps
import com.veyrion.nexcut.ui.Glyph
import com.veyrion.nexcut.ui.MaterialIcons
import com.veyrion.nexcut.ui.Palette
import com.veyrion.nexcut.ui.Radii
import com.veyrion.nexcut.ui.Type
import com.veyrion.nexcut.ui.common.pressScale
import com.veyrion.nexcut.ui.editor.panels.Tabs
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val RESOLUTIONS = listOf(480, 720, 1080, 1440, 2160)
private val RESOLUTION_LABELS = listOf("480p", "720p", "1080p", "2k", "4k")
private val FRAME_RATES = listOf(24, 25, 30, 50, 60)
/** The bitrate stops, megabits a second. */
private val MBPS = listOf(5, 10, 20, 50, 100)
private val GIF_SIZES = listOf(240, 320, 480)
private val GIF_RATES = listOf(8, 10, 15)

/** The resolution an export uses: the one chosen, or the canvas's own up to 4K. */
fun exportResolutionOf(vm: EditorViewModel): Int {
    val t = vm.timeline
    val short = t?.let { min(it.width.toInt(), it.height.toInt()) } ?: 1080
    return vm.exportResolution ?: RESOLUTIONS.lastOrNull { it <= max(short, 480) } ?: 1080
}

/** The bitrate an export uses, kilobits a second: the one chosen, or the one suggested for its size. */
fun exportKbps(vm: EditorViewModel, width: Int, height: Int): Int =
    vm.exportMbps?.let { it * 1000 } ?: suggestedBitrateKbps(width.toUInt(), height.toUInt(), vm.exportFps.toUInt()).toInt()

/**
 * The export settings, dropped down from the top over the dimmed editor: Video or GIF, then the
 * resolution, frame rate and bitrate on stepped sliders, and the size the file will come to.
 */
@Composable
fun ExportSheet(vm: EditorViewModel, onExport: () -> Unit) {
    val t = vm.timeline ?: return
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    BackHandler { vm.exportSheet = false }
    Box(
        Modifier.fillMaxSize().background(Color(0xA6000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.exportSheet = false },
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visibleState = shown,
            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(180)) { -it } + fadeOut(tween(140)),
        ) {
            val sheetShape = RoundedCornerShape(bottomStart = Radii.Sheet, bottomEnd = Radii.Sheet)
            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .clip(sheetShape)
                    .background(Palette.SurfaceElevated)
                    .border(0.85.dp, Palette.HairlineStrong, sheetShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .statusBarsPadding()
                    .padding(bottom = 18.dp),
            ) {
                val curPriceKey = com.veyrion.nexcut.account.NexCutEconomy.exportPriceKey(
                    isGif = vm.exportGif,
                    isPhoto = vm.exportPhoto,
                    resolution = exportResolutionOf(vm),
                )
                val curExportPrice = com.veyrion.nexcut.account.NexCutEconomy.priceOf(curPriceKey)
                Row(
                    Modifier.fillMaxWidth().height(54.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        Tabs(if (vm.photoTab) listOf("Vídeo", "GIF", "Foto") else listOf("Vídeo", "GIF"), if (vm.exportPhoto) 2 else if (vm.exportGif) 1 else 0) {
                            vm.exportGif = it == 1
                            vm.exportPhoto = it == 2
                        }
                    }
                    val chipSource = remember { MutableInteractionSource() }
                    val chipShape = RoundedCornerShape(Radii.Chip)
                    Row(
                        Modifier
                            .height(34.dp)
                            .pressScale(chipSource, 0.95f)
                            .clip(chipShape)
                            .background(Palette.Card)
                            .border(0.75.dp, Palette.HairlineSubtle, chipShape)
                            .clickable(interactionSource = chipSource, indication = null) { vm.exportSheet = false }
                            .padding(start = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val label = when {
                            vm.exportGif -> "GIF"
                            else -> resolutionLabel(exportResolutionOf(vm))
                        }
                        Text(label, style = Type.BodyStrong.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
                        Glyph(MaterialIcons.ArrowDropUp, Palette.TextSecondary, size = 20.dp)
                    }
                    Spacer(Modifier.width(8.dp))
                    val exportSource = remember { MutableInteractionSource() }
                    val exportShape = RoundedCornerShape(Radii.Chip)
                    Row(
                        Modifier
                            .height(34.dp)
                            .pressScale(exportSource, 0.95f)
                            .clip(exportShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFF2D479), Color(0xFFD8B454), Color(0xFFB89130)),
                                ),
                            )
                            .border(0.6.dp, Color(0xFFFFF3C4).copy(alpha = 0.55f), exportShape)
                            .clickable(interactionSource = exportSource, indication = null) { vm.exportSheet = false; onExport() }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Exportar", style = Type.BodyStrong.copy(color = Palette.OnAccent, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold))
                        com.veyrion.nexcut.account.CoinPriceBadge(price = curExportPrice, compact = true)
                    }
                    Spacer(Modifier.width(16.dp))
                }
                if (vm.exportGif) {
                    val size = GIF_SIZES.indexOf(vm.gifSize).coerceAtLeast(0)
                    SettingSlider("Resolución", "Archivos pequeños cargan más rápido", GIF_SIZES.map { "${it}p" }, size.toFloat()) {
                        vm.gifSize = GIF_SIZES[it.roundToInt().coerceIn(0, GIF_SIZES.size - 1)]
                    }
                    val rate = GIF_RATES.indexOf(vm.gifFps).coerceAtLeast(0)
                    SettingSlider("Fotogramas por segundo", "Más imágenes, movimiento más fluido", GIF_RATES.map { "$it" }, rate.toFloat()) {
                        vm.gifFps = GIF_RATES[it.roundToInt().coerceIn(0, GIF_RATES.size - 1)]
                    }
                    Divider()
                    ExportSummaryPill(
                        "Imagen en bucle · $curExportPrice NC al completar",
                        Modifier.align(Alignment.CenterHorizontally),
                    )
                    return@Column
                }
                val res = exportResolutionOf(vm)
                val r = RESOLUTIONS.indexOf(res).coerceAtLeast(0)
                SettingSlider("Resolución", RESOLUTION_HINTS[r], RESOLUTION_LABELS, r.toFloat()) {
                    vm.exportResolution = RESOLUTIONS[it.roundToInt().coerceIn(0, RESOLUTIONS.size - 1)]
                }
                if (vm.exportPhoto) {
                    Divider()
                    ExportSummaryPill(
                        "Fotograma actual como foto · $curExportPrice NC al guardar",
                        Modifier.align(Alignment.CenterHorizontally),
                    )
                    return@Column
                }
                val f = FRAME_RATES.indexOf(vm.exportFps).coerceAtLeast(2)
                SettingSlider("Tasa de fotogramas", if (vm.exportFps >= 50) "Movimiento muy fluido" else "Movimiento fluido estándar", FRAME_RATES.map { "$it" }, f.toFloat()) {
                    vm.exportFps = FRAME_RATES[it.roundToInt().coerceIn(0, FRAME_RATES.size - 1)]
                }
                val dims = exportSize(t.width, t.height, res.toUInt())
                val suggested = (suggestedBitrateKbps(dims[0], dims[1], vm.exportFps.toUInt()).toInt() / 1000.0).roundToInt().coerceAtLeast(1)
                val mbps = vm.exportMbps ?: suggested
                SettingSlider("Tasa de bits (Mbps)", "Sugerido para este vídeo: $suggested", MBPS.map { "$it" }, mbpsToPosition(mbps), continuous = true) {
                    val chosen = positionToMbps(it)
                    // the suggestion is sticky, so it can be found again
                    vm.exportMbps = if (abs(chosen - suggested) <= max(1, suggested / 10)) null else chosen
                }
                Divider()
                val kbps = exportKbps(vm, dims[0].toInt(), dims[1].toInt())
                val mb = (kbps + 128) / 8.0 / 1000.0 * (t.durationUs / 1e6)
                ExportSummaryPill(
                    "~%s MB · $curExportPrice NC al completar".format(if (mb < 10) "%.1f".format(mb) else "${mb.roundToInt()}"),
                    Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

private val RESOLUTION_HINTS = listOf(
    "Archivo pequeño para compartir rápido",
    "Bueno para la mayoría de apps",
    "Nítido en cualquier teléfono",
    "Extra nítido en pantallas grandes",
    "Máximo detalle, archivo más grande",
)

@Composable
private fun Divider() {
    Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth().height(0.75.dp).background(Palette.HairlineSubtle))
}

@Composable
private fun ExportSummaryPill(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Radii.Pill)
    Box(
        modifier
            .clip(shape)
            .background(Palette.Card)
            .border(0.75.dp, Palette.HairlineSubtle, shape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(text, style = Type.Small.copy(color = Palette.TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
    }
}

/** Where [mbps] sits on the bitrate slider: between its stops, on a log scale. */
private fun mbpsToPosition(mbps: Int): Float {
    val v = mbps.coerceIn(MBPS.first(), MBPS.last()).toDouble()
    val i = MBPS.indexOfLast { it <= v }.coerceIn(0, MBPS.size - 2)
    val a = MBPS[i].toDouble()
    val b = MBPS[i + 1].toDouble()
    return (i + (ln(v) - ln(a)) / (ln(b) - ln(a))).toFloat()
}

private fun positionToMbps(position: Float): Int {
    val p = position.coerceIn(0f, (MBPS.size - 1).toFloat())
    val i = p.toInt().coerceIn(0, MBPS.size - 2)
    val f = p - i
    return exp(ln(MBPS[i].toDouble()) + f * (ln(MBPS[i + 1].toDouble()) - ln(MBPS[i].toDouble()))).roundToInt()
}

/**
 * A setting's row: its name with a hint at the right, a track with a tick at each stop and a white
 * thumb, and the stops' names under it. Stepped unless [continuous].
 */
@Composable
private fun SettingSlider(title: String, hint: String, labels: List<String>, position: Float, continuous: Boolean = false, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = Type.Body.copy(fontSize = 16.sp, color = Palette.DockText), modifier = Modifier.weight(1f))
            Text(hint, style = Type.Small.copy(fontSize = 13.sp))
        }
        Spacer(Modifier.height(12.dp))
        val last = (labels.size - 1).toFloat()
        BoxWithConstraints(Modifier.fillMaxWidth().height(28.dp)) {
            val widthPx = constraints.maxWidth.toFloat()
            fun at(x: Float): Float {
                val p = (x / widthPx * last).coerceIn(0f, last)
                return if (continuous) p else p.roundToInt().toFloat()
            }
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(labels, continuous) { detectTapGestures { onChange(at(it.x)) } }
                    .pointerInput(labels, continuous) { detectDragGestures { change, _ -> onChange(at(change.position.x)) } },
            ) {
                val y = size.height / 2
                val x = size.width * (position / last)
                drawLine(Color(0xFF2B2B36), Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), StrokeCap.Round)
                for (i in 1 until labels.size - 1) {
                    val tx = size.width * i / last
                    drawLine(if (tx <= x) Palette.Gold else Color(0xFF474756), Offset(tx, y - 5.dp.toPx()), Offset(tx, y + 5.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                }
                drawLine(
                    Brush.horizontalGradient(listOf(Color(0xFFB89130), Palette.Accent, Palette.Gold)),
                    Offset(0f, y),
                    Offset(x, y),
                    3.dp.toPx(),
                    StrokeCap.Round,
                )
                val cx = x.coerceIn(11.dp.toPx(), size.width - 11.dp.toPx())
                drawCircle(Palette.Gold.copy(alpha = 0.24f), 14.dp.toPx(), Offset(cx, y))
                drawCircle(Palette.Gold, 9.5.dp.toPx(), Offset(cx, y))
                drawCircle(Palette.OnAccent, 3.2.dp.toPx(), Offset(cx, y))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l ->
                Text(
                    l,
                    style = Type.Small.copy(fontSize = 13.sp, color = Palette.DockText),
                    textAlign = when (i) {
                        0 -> TextAlign.Start
                        labels.size - 1 -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
