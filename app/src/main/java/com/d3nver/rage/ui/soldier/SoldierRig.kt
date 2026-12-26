package com.d3nver.rage.ui.soldier

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.util.LruCache
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min

/**
 * One drawing from the character sheets, cut into parts that move on their own.
 *
 * Every part is a picture on a grid. For each moment of the loop the file says how far each grid point
 * has moved, so an arm turns at the shoulder and a cape ripples without redrawing anything.
 * All positions are in drawing units; the whole stage is [STAGE_W] by [STAGE_H].
 */
class SoldierRig private constructor(
    private val frames: Int,
    private val fps: Int,
    private val offsetX: Float,
    private val offsetY: Float,
    private val centerX: Float,
    private val shoulderY: Float,
    private val footY: Float,
    private val wingRoots: FloatArray,
    private val parts: List<Part>,
    private val sparks: List<Spark>,
) {
    /** How much bigger or smaller than drawn each region should look. 0 = as drawn. */
    data class Shape(val upper: Float = 0f, val lower: Float = 0f, val belly: Float = 0f)

    private class Part(
        val kind: Int, val x: Float, val y: Float, val w: Float, val h: Float,
        val cols: Int, val rows: Int, val steps: Int, val scale: Float, val moves: ByteArray, val picture: Bitmap,
    ) {
        val points = FloatArray((cols + 1) * (rows + 1) * 2)
    }

    private class Spark(
        val behind: Boolean, val x: Float, val y: Float, val left: Float, val top: Float,
        val w: Float, val h: Float, val track: ShortArray, val picture: Bitmap,
    )

    val bytes: Int = parts.sumOf { it.picture.byteCount } + sparks.sumOf { it.picture.byteCount }
    val loopMillis: Long = frames * 1000L / fps

    /**
     * Draws the soldier at [millis] into the loop, on a canvas scaled to drawing units.
     * [wings] is another drawing whose wings are worn behind this body, opened by [wingsOpen]: 0 is folded away, 1 is full size.
     */
    fun draw(canvas: Canvas, millis: Float, shape: Shape, wings: SoldierRig?, wingsOpen: Float) {
        val t = (millis / loopMillis).mod(1f)
        canvas.save()
        canvas.translate(offsetX, offsetY)
        sparks.forEach { if (it.behind) drawSpark(canvas, it, t) }
        var wingsDrawn = wings == null || wingsOpen <= 0.01f
        for (part in parts) {
            if (!wingsDrawn && part.kind >= CAPE) {
                drawBorrowedWings(canvas, wings!!, millis, wingsOpen)
                wingsDrawn = true
            }
            drawPart(canvas, part, t, if (part.kind == FIRE || part.kind == HEAD || part.kind == EYE) null else shape)
        }
        sparks.forEach { if (!it.behind) drawSpark(canvas, it, t) }
        canvas.restore()
    }

    private fun drawBorrowedWings(canvas: Canvas, from: SoldierRig, millis: Float, open: Float) {
        val t = (millis / from.loopMillis).mod(1f)
        from.parts.forEach { part ->
            val side = when (part.kind) { WING_LEFT -> 0; WING_RIGHT -> 2; else -> return@forEach }
            canvas.save()
            canvas.translate(wingRoots[side], wingRoots[side + 1])
            canvas.scale(open, open)
            canvas.rotate((1 - open).coerceAtLeast(0f) * if (side == 0) -50f else 50f)
            canvas.translate(-from.wingRoots[side], -from.wingRoots[side + 1])
            from.drawPart(canvas, part, t, null)
            canvas.restore()
        }
    }

    private fun drawPart(canvas: Canvas, p: Part, t: Float, shape: Shape?) {
        val at = t * p.steps
        val from = floor(at).toInt()
        val mix = at - from
        val perStep = p.points.size
        val a = from % p.steps * perStep
        val b = (from + 1) % p.steps * perStep
        val unit = p.scale / 127f
        var i = 0
        for (row in 0..p.rows) {
            val y0 = p.y + p.h * row / p.rows
            for (col in 0..p.cols) {
                var x = p.x + p.w * col / p.cols + unit * (p.moves[a + i] * (1 - mix) + p.moves[b + i] * mix)
                var y = y0 + unit * (p.moves[a + i + 1] * (1 - mix) + p.moves[b + i + 1] * mix)
                if (shape != null) {
                    val dx = x - centerX
                    val chest = bump(y, shoulderY + 0.5f, 1.15f)
                    val waist = bump(y, shoulderY + 2.1f, 1.05f)
                    val thighs = bump(y, footY - 1.7f, 1.15f)
                    // each leg gets thicker around its own middle, not around the gap between them
                    val leg = if (dx < 0) dx + 1.05f else dx - 1.05f
                    x += dx * (0.2f * shape.upper * chest + 0.26f * shape.belly * waist) +
                        leg * min(1f, abs(dx) / 0.5f) * 0.32f * shape.lower * thighs
                    y += (y - shoulderY - 2.1f) * 0.12f * shape.belly * waist
                }
                p.points[i++] = x
                p.points[i++] = y
            }
        }
        canvas.drawBitmapMesh(p.picture, p.cols, p.rows, p.points, 0, null, 0, paint.apply { alpha = 255 })
    }

    private fun drawSpark(canvas: Canvas, s: Spark, t: Float) {
        val i = (t * frames).toInt().coerceIn(0, frames - 1) * 5
        val alpha = s.track[i + 3] / 1000f
        if (alpha <= 0.01f) return
        val size = s.track[i + 2] / 1000f
        matrix.reset()
        matrix.setScale(s.w / s.picture.width, s.h / s.picture.height)
        matrix.postTranslate(s.left - s.x, s.top - s.y)
        matrix.postRotate(s.track[i + 4] / 50f)
        matrix.postScale(size, size)
        matrix.postTranslate(s.x + s.track[i] / 1000f, s.y + s.track[i + 1] / 1000f)
        canvas.drawBitmap(s.picture, matrix, paint.apply { this.alpha = (alpha * 255).toInt().coerceIn(0, 255) })
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val matrix = Matrix()

    companion object {
        const val STAGE_W = 13.44f
        const val STAGE_H = 14.24f

        private const val FIRE = 0
        private const val WING_LEFT = 1
        private const val WING_RIGHT = 2
        private const val CAPE = 3
        private const val HEAD = 7
        private const val EYE = 10

        private val cache = object : LruCache<Int, SoldierRig>(40 * 1024) {
            override fun sizeOf(key: Int, value: SoldierRig) = value.bytes / 1024 + 1
        }

        private fun bump(y: Float, center: Float, width: Float): Float = ((y - center) / width).let { exp(-it * it) }

        fun cached(drawing: Int): SoldierRig? = cache[drawing]

        /** Reads a drawing from the app's assets. Slow the first time, so call it off the main thread. */
        fun load(assets: AssetManager, drawing: Int): SoldierRig = cache[drawing] ?: run {
            val file = "soldiers/${drawing.toString().padStart(2, '0')}.rig"
            parse(assets.open(file).use { it.readBytes() }).also { cache.put(drawing, it) }
        }

        private fun parse(bytes: ByteArray): SoldierRig = DataInputStream(ByteArrayInputStream(bytes)).run {
            check(readInt() == 0x52494731) { "not a soldier file" }   // "RIG1"
            val frames = readShort().toInt()
            val fps = readShort().toInt()
            val f = FloatArray(9) { readFloat() }
            fun picture(): Bitmap {
                val data = ByteArray(readInt()).also { readFully(it) }
                return checkNotNull(BitmapFactory.decodeByteArray(data, 0, data.size)) { "picture can't be read" }
            }
            val parts = List(readShort().toInt()) {
                val kind = readByte().toInt()
                val x0 = readFloat(); val y0 = readFloat(); val x1 = readFloat(); val y1 = readFloat()
                val cols = readShort().toInt(); val rows = readShort().toInt(); val steps = readShort().toInt()
                val scale = readFloat()
                val moves = ByteArray((cols + 1) * (rows + 1) * 2 * steps).also { readFully(it) }
                Part(kind, x0, y0, x1 - x0, y1 - y0, cols, rows, steps, scale, moves, picture())
            }
            val sparks = List(readShort().toInt()) {
                val behind = readByte().toInt() == 1
                val b = FloatArray(6) { readFloat() }
                val track = ShortArray(frames * 5) { readShort() }
                Spark(behind, b[0], b[1], b[2], b[3], b[4], b[5], track, picture())
            }
            SoldierRig(frames, fps, f[0], f[1], f[2], f[3], f[4], f.copyOfRange(5, 9), parts, sparks)
        }
    }
}
