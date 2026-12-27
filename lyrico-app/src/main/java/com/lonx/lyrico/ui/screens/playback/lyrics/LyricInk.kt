package com.lonx.lyrico.ui.screens.playback.lyrics

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.roundToInt

/** 直接对字形的 Alpha 蒙版做线性采样，避免复合着色器忽略子纹理的过滤标志造成逐像素跳动。 */
internal class LyricInk private constructor(image: ImageBitmap) {
    private val ink = image.asAndroidBitmap()
    private val interpolate = Build.VERSION.SDK_INT < 33
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        if (interpolate) xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val transform = Matrix()
    private lateinit var gradient: LinearGradient
    private var foreground = 0
    private var background = 0

    fun begin(scope: DrawScope, rise: Float, sung: Color, waiting: Color) {
        if (interpolate) scope.drawContext.canvas.nativeCanvas.saveLayer(
            0f, -rise - 1f, scope.size.width, scope.size.height, null,
        )
        val front = sung.toArgb()
        val back = waiting.toArgb()
        if (foreground == front && background == back && ::gradient.isInitialized) return
        foreground = front
        background = back
        gradient = LinearGradient(-1f, 0f, 1f, 0f, front, back, Shader.TileMode.CLAMP)
    }

    fun end(scope: DrawScope) {
        if (interpolate) scope.drawContext.canvas.nativeCanvas.restore()
    }

    fun draw(scope: DrawScope, bounds: Rect, lift: Float, x: Float, radius: Float) {
        if (bounds.isEmpty) return
        val left = x - abs(radius)
        val right = x + abs(radius)
        if (left >= bounds.right || right <= bounds.left) {
            paint.shader = null
            paint.color = if ((left >= bounds.right) == (radius > 0f)) foreground else background
        } else {
            transform.setScale(radius, 1f)
            transform.postTranslate(x, 0f)
            gradient.setLocalMatrix(transform)
            paint.color = android.graphics.Color.WHITE
            paint.shader = gradient
        }
        val canvas = scope.drawContext.canvas.nativeCanvas
        if (interpolate) {
            // 旧版系统会把渐变蒙版的位置吸附到整数像素。相邻两行按小数权重相加，
            // 整句只隔离一次，避免改变底层封面或背景色。
            val y = lift.toInt().toFloat()
            val alpha = paint.alpha
            val next = (alpha * (lift - y)).roundToInt()
            paint.alpha = alpha - next
            if (paint.alpha > 0) drawAt(canvas, bounds, y)
            paint.alpha = next
            if (next > 0) drawAt(canvas, bounds, y + 1f)
        } else {
            drawAt(canvas, bounds, lift)
        }
    }

    private fun drawAt(canvas: android.graphics.Canvas, bounds: Rect, lift: Float) {
        canvas.save()
        canvas.translate(0f, -lift)
        canvas.clipRect(bounds.left, bounds.top, bounds.right, bounds.bottom)
        canvas.drawBitmap(ink, 0f, 0f, paint)
        canvas.restore()
    }

    companion object {
        fun create(scope: CacheDrawScope, size: IntSize, draw: DrawScope.() -> Unit): LyricInk? {
            // 每像素只存一字节。限制单行缓存不超过 4 MiB，极长段落改走矢量绘制。
            if (size.width !in 1..4096 || size.height !in 1..4096 || size.width.toLong() * size.height > 4_194_304) {
                return null
            }
            val image = ImageBitmap(size.width, size.height, ImageBitmapConfig.Alpha8)
            CanvasDrawScope().draw(scope, scope.layoutDirection, Canvas(image), scope.size, draw)
            return LyricInk(image)
        }
    }
}
