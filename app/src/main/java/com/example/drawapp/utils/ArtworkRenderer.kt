package com.example.drawapp.utils

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.DiscretePathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import com.example.drawapp.model.Artwork
import com.example.drawapp.model.BackgroundStyle
import com.example.drawapp.model.BrushType
import com.example.drawapp.model.Stroke
import kotlin.math.max

object ArtworkRenderer {

    fun renderArtworkToCanvas(
        canvas: Canvas,
        artwork: Artwork,
        activeLayerId: String? = null,
        activeStroke: Stroke? = null
    ) {
        val w = artwork.width.toFloat()
        val h = artwork.height.toFloat()

        // 1. Фон полотна
        drawBackground(canvas, artwork, w, h)

        // 2. Шари (від нижнього до верхнього)
        val sortedLayers = artwork.layers.sortedBy { it.orderIndex }
        for (layer in sortedLayers) {
            if (!layer.isVisible) continue

            val layerAlpha = (layer.opacity.coerceIn(0f, 1f) * 255).toInt()
            val checkpoint = canvas.saveLayerAlpha(0f, 0f, w, h, layerAlpha)

            // Імпортоване зображення на шарі (якщо є)
            layer.baseBitmap?.let { bmp ->
                val dest = RectF(0f, 0f, w, h)
                canvas.drawBitmap(bmp, null, dest, null)
            }

            // Збережені штрихи
            for (stroke in layer.strokes) {
                drawStroke(canvas, stroke)
            }

            // Поточний активний штрих у реальному часі
            if (layer.id == activeLayerId && activeStroke != null) {
                drawStroke(canvas, activeStroke)
            }

            canvas.restoreToCount(checkpoint)
        }
    }

    fun renderToBitmap(artwork: Artwork, maxDimension: Int? = null): Bitmap {
        var targetW = artwork.width.coerceAtLeast(1)
        var targetH = artwork.height.coerceAtLeast(1)
        var scale = 1f

        if (maxDimension != null && max(targetW, targetH) > maxDimension) {
            scale = maxDimension.toFloat() / max(targetW, targetH).toFloat()
            targetW = (targetW * scale).toInt().coerceAtLeast(1)
            targetH = (targetH * scale).toInt().coerceAtLeast(1)
        }

        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (scale != 1f) {
            canvas.scale(scale, scale)
        }
        renderArtworkToCanvas(canvas, artwork)
        return bitmap
    }

    private fun drawBackground(canvas: Canvas, artwork: Artwork, w: Float, h: Float) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (artwork.backgroundStyle) {
            BackgroundStyle.SOLID -> {
                bgPaint.color = artwork.backgroundColor
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            BackgroundStyle.GRADIENT -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    artwork.backgroundColor,
                    artwork.backgroundSecondaryColor,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
            BackgroundStyle.GRID -> {
                bgPaint.color = artwork.backgroundColor
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val linePaint = Paint().apply {
                    color = artwork.backgroundSecondaryColor
                    strokeWidth = 2f
                }
                val step = 60f
                var x = step
                while (x < w) {
                    canvas.drawLine(x, 0f, x, h, linePaint)
                    x += step
                }
                var y = step
                while (y < h) {
                    canvas.drawLine(0f, y, w, y, linePaint)
                    y += step
                }
            }
            BackgroundStyle.DOTS -> {
                bgPaint.color = artwork.backgroundColor
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = artwork.backgroundSecondaryColor
                }
                val step = 50f
                var x = step
                while (x < w) {
                    var y = step
                    while (y < h) {
                        canvas.drawCircle(x, y, 4f, dotPaint)
                        y += step
                    }
                    x += step
                }
            }
            BackgroundStyle.LINED -> {
                bgPaint.color = artwork.backgroundColor
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val linePaint = Paint().apply {
                    color = artwork.backgroundSecondaryColor
                    strokeWidth = 2.5f
                }
                val step = 65f
                var y = step
                while (y < h) {
                    canvas.drawLine(0f, y, w, y, linePaint)
                    y += step
                }
            }
        }
    }

    private fun drawStroke(canvas: Canvas, stroke: Stroke) {
        if (stroke.points.isEmpty()) return

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke.strokeWidth.coerceAtLeast(1f)
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = stroke.color
            alpha = (stroke.alpha.coerceIn(0f, 1f) * 255).toInt()
        }

        when (stroke.brushType) {
            BrushType.PENCIL -> Unit
            BrushType.MARKER -> {
                paint.strokeCap = Paint.Cap.SQUARE
                paint.alpha = (stroke.alpha * 0.65f * 255).toInt()
            }
            BrushType.AIRBRUSH -> {
                val blurRadius = (stroke.strokeWidth * 0.45f).coerceAtLeast(1f)
                paint.maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
            }
            BrushType.TEXTURED -> {
                paint.pathEffect = DiscretePathEffect(8f, 3.5f)
            }
            BrushType.SPRAY -> {
                val gap = (stroke.strokeWidth * 0.85f).coerceAtLeast(4f)
                paint.pathEffect = DashPathEffect(floatArrayOf(2f, gap), 0f)
                paint.maskFilter = BlurMaskFilter(2f, BlurMaskFilter.Blur.NORMAL)
            }
            BrushType.ERASER -> {
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                paint.alpha = 255
            }
        }

        val path = Path()
        val first = stroke.points.first()
        path.moveTo(first.x, first.y)

        if (stroke.points.size == 1) {
            path.lineTo(first.x + 0.1f, first.y + 0.1f)
        } else {
            for (i in 1 until stroke.points.size) {
                val prev = stroke.points[i - 1]
                val curr = stroke.points[i]
                val midX = (prev.x + curr.x) / 2f
                val midY = (prev.y + curr.y) / 2f
                path.quadTo(prev.x, prev.y, midX, midY)
            }
            val last = stroke.points.last()
            path.lineTo(last.x, last.y)
        }

        canvas.drawPath(path, paint)
    }
}