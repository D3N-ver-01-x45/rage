package com.d3nver.rage.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.d3nver.rage.domain.BodyArt
import com.d3nver.rage.domain.Muscle
import com.d3nver.rage.ui.lottie.motionOn
import com.d3nver.rage.ui.theme.RageColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Paints the anatomy drawings in assets/muscles: a grey body, and any set of muscles in red on top. */
private object BodyPainter {
    private class Art(val body: Bitmap, val parts: ByteArray) {
        val image = body.asImageBitmap()
    }

    /** What a lit pixel turns into, by how bright the grey one was. Dark outlines stay dark. */
    private val red = IntArray(256) { v ->
        val f = v / 111f // the brightness every muscle was evened out to
        val shine = ((f - 0.95f) * 200f).coerceIn(0f, 255f)
        fun c(x: Float) = x.coerceIn(0f, 255f).toInt()
        (255 shl 24) or (c(227 * f) shl 16) or (c(25 * f + shine) shl 8) or c(43 * f + shine)
    }

    private val art = arrayOfNulls<Art>(BodyArt.Side.entries.size)
    private val loading = Mutex()
    private val done = object : LruCache<String, ImageBitmap>(24 shl 20) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    fun ready(key: String): ImageBitmap? = done.get(key)
    fun readyBody(side: BodyArt.Side): ImageBitmap? = art[side.ordinal]?.image

    private suspend fun load(context: Context, side: BodyArt.Side): Art = loading.withLock {
        art[side.ordinal] ?: run {
            fun read(name: String) = context.assets.open("muscles/$name").use { checkNotNull(BitmapFactory.decodeStream(it)) }
            val body = read("body_${side.file}.webp")
            val map = read("body_${side.file}_parts.png")
            val px = IntArray(map.width * map.height).also { map.getPixels(it, 0, map.width, 0, 0, map.width, map.height) }
            Art(body, ByteArray(px.size) { (px[it] and 0xFF).toByte() }).also { art[side.ordinal] = it }
        }
    }

    suspend fun body(context: Context, side: BodyArt.Side): ImageBitmap = withContext(Dispatchers.Default) { load(context, side).image }

    /** Only the lit muscles, the same size as the body, so they can glow on their own. */
    suspend fun lit(context: Context, side: BodyArt.Side, muscles: Collection<Muscle>, key: String): ImageBitmap = withContext(Dispatchers.Default) {
        val a = load(context, side)
        paint(a, BodyArt.numbers(muscles), 0, 0, a.body.width, a.body.height, keepGrey = false).also { done.put(key, it) }
    }

    /** A square close-up of one muscle on the grey body. */
    suspend fun closeUp(context: Context, m: Muscle, key: String): ImageBitmap = withContext(Dispatchers.Default) {
        val a = load(context, BodyArt.side(m))
        val on = BodyArt.numbers(listOf(m))
        val w = a.body.width
        var left = w; var right = 0; var top = a.body.height; var bottom = 0
        a.parts.forEachIndexed { i, p ->
            if (p.toInt() in on) {
                val x = i % w; val y = i / w
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
        // room around it, so you still see where on the body you are
        val size = (maxOf(right - left, bottom - top) * 1.25f).toInt().coerceIn(w * 9 / 20, w)
        val x = ((left + right - size) / 2).coerceIn(0, w - size)
        val y = ((top + bottom - size) / 2).coerceIn(0, a.body.height - size)
        paint(a, on, x, y, size, size, keepGrey = true).also { done.put(key, it) }
    }

    private fun paint(a: Art, on: Set<Int>, x: Int, y: Int, w: Int, h: Int, keepGrey: Boolean): ImageBitmap {
        val px = IntArray(w * h)
        a.body.getPixels(px, 0, w, x, y, w, h)
        val lit = BooleanArray(256) { it in on }
        for (row in 0 until h) for (col in 0 until w) {
            val i = row * w + col
            if (lit[a.parts[(y + row) * a.body.width + x + col].toInt() and 0xFF]) px[i] = red[(px[i] shr 16) and 0xFF]
            else if (!keepGrey) px[i] = 0
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}

/** Front and back side by side with every one of [muscles] glowing. */
@Composable
fun BodyMap(muscles: List<Muscle>, height: Dp, modifier: Modifier = Modifier) {
    val glow = if (motionOn()) {
        rememberInfiniteTransition(label = "muscles")
            .animateFloat(1f, 0.72f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "glow")
    } else null
    Row(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = muscles.joinToString { it.label } },
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        BodyArt.Side.entries.forEach { side ->
            val context = LocalContext.current
            val key = side.file + muscles.joinToString { it.name }
            val body by produceState(BodyPainter.readyBody(side), side) { value = BodyPainter.body(context, side) }
            val lit by produceState(BodyPainter.ready(key), key) { value = BodyPainter.ready(key) ?: BodyPainter.lit(context, side, muscles, key) }
            Box(Modifier.weight(1f, fill = false).height(height).aspectRatio(0.523f)) {
                body?.let { Image(it, null, Modifier.matchParentSize(), filterQuality = FilterQuality.Medium) }
                lit?.let { Image(it, null, Modifier.matchParentSize().graphicsLayer { alpha = glow?.value ?: 1f }, filterQuality = FilterQuality.Medium) }
            }
        }
    }
}

/** One muscle up close in a round badge. */
@Composable
fun MuscleBadge(muscle: Muscle, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val key = "badge ${muscle.name}"
    val image by produceState(BodyPainter.ready(key), key) { value = BodyPainter.ready(key) ?: BodyPainter.closeUp(context, muscle, key) }
    Box(
        modifier.size(size).clip(CircleShape).background(RageColors.Void).border(2.dp, RageColors.Scar, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        image?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop, filterQuality = FilterQuality.Medium) }
    }
}
