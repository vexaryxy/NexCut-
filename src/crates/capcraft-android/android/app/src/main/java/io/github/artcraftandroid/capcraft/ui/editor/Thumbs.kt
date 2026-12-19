package io.github.artcraftandroid.capcraft.ui.editor

import android.graphics.Bitmap
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.runtime.mutableIntStateOf
import io.github.artcraftandroid.capcraft.core.filmstrip
import io.github.artcraftandroid.capcraft.core.still
import io.github.artcraftandroid.capcraft.core.waveform
import io.github.artcraftandroid.capcraft.engine.Threads
import io.github.artcraftandroid.capcraft.engine.toBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The timeline's pictures and waveforms, made off the main thread and kept in memory. A miss starts
 * the work and returns null; [version] changes when anything arrives, so the timeline redraws.
 */
object Thumbs {
    private const val MIN_CACHE_BYTES = 12 * 1024 * 1024
    private const val MAX_CACHE_BYTES = 48 * 1024 * 1024
    private const val DEFAULT_CACHE_BYTES = 24 * 1024 * 1024
    private const val FAILURE_COOLDOWN_MS = 30_000L

    val version = mutableIntStateOf(0)
    private val scope = CoroutineScope(SupervisorJob() + Threads.thumbnails)
    private val strips = object : LruCache<String, Bitmap>(DEFAULT_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val waves = LruCache<String, FloatArray>(256)
    private val pending = ConcurrentHashMap.newKeySet<String>()
    private val failedAt = ConcurrentHashMap<String, Long>()

    /** Sizes the thumbnail cache proportionally to the device heap so low-RAM phones stay stable. */
    fun configure(maxMemoryBytes: Long) {
        val target = (maxMemoryBytes / 10L).coerceIn(MIN_CACHE_BYTES.toLong(), MAX_CACHE_BYTES.toLong()).toInt()
        strips.resize(target)
    }

    /** Gives back cached thumbnails when memory is low or the editor moves to the background. */
    fun trim(clearAll: Boolean) {
        if (clearAll) {
            strips.evictAll()
            waves.evictAll()
            failedAt.clear()
        } else {
            strips.trimToSize(strips.maxSize() / 2)
            waves.trimToSize(waves.maxSize() / 2)
        }
    }

    private fun coolingDown(key: String): Boolean {
        val at = failedAt[key] ?: return false
        if (SystemClock.uptimeMillis() - at < FAILURE_COOLDOWN_MS) return true
        failedAt.remove(key)
        return false
    }

    /** A strip of [count] frames of [path] between two source times, [height] pixels tall. */
    fun strip(path: String, fromUs: Long, toUs: Long, count: Int, height: Int): Bitmap? {
        val key = "s|$path|$fromUs|$toUs|$count|$height"
        strips.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        if (!coolingDown(key) && pending.add(key)) {
            scope.launch {
                val bmp = try {
                    filmstrip(path, fromUs, toUs, count.toUInt(), height.toUInt()).toBitmap()
                } catch (_: Throwable) {
                    null
                }
                if (bmp != null) {
                    failedAt.remove(key)
                    strips.put(key, bmp)
                } else {
                    failedAt[key] = SystemClock.uptimeMillis()
                }
                pending.remove(key)
                if (bmp != null) version.intValue++
            }
        }
        return null
    }

    /** A still (a photo, or a frame of a video at [atUs]) [width] pixels across. */
    fun still(path: String, atUs: Long, width: Int): Bitmap? {
        val key = "p|$path|$atUs|$width"
        strips.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        if (!coolingDown(key) && pending.add(key)) {
            scope.launch {
                val bmp = try {
                    still(path, atUs, width.toUInt()).toBitmap()
                } catch (_: Throwable) {
                    null
                }
                if (bmp != null) {
                    failedAt.remove(key)
                    strips.put(key, bmp)
                } else {
                    failedAt[key] = SystemClock.uptimeMillis()
                }
                pending.remove(key)
                if (bmp != null) version.intValue++
            }
        }
        return null
    }

    /** [buckets] peaks of [path] between two source times, 0..1. */
    fun wave(path: String, project: String, fromUs: Long, toUs: Long, buckets: Int): FloatArray? {
        val key = "w|$path|$fromUs|$toUs|$buckets"
        waves.get(key)?.let { return it }
        if (!coolingDown(key) && pending.add(key)) {
            scope.launch {
                val data = try {
                    waveform(path, project, fromUs, toUs, buckets.toUInt()).toFloatArray()
                } catch (_: Throwable) {
                    null
                }
                if (data != null) {
                    failedAt.remove(key)
                    waves.put(key, data)
                } else {
                    failedAt[key] = SystemClock.uptimeMillis()
                }
                pending.remove(key)
                if (data != null) version.intValue++
            }
        }
        return null
    }
}
