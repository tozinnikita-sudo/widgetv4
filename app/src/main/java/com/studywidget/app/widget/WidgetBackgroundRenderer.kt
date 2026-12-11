package com.studywidget.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.studywidget.app.data.AppearanceSettings
import com.studywidget.app.data.BackgroundStyle
import com.studywidget.app.data.IconStyle

object WidgetBackgroundRenderer {

    fun renderBackgroundFrame(
        settings: AppearanceSettings,
        frameIndex: Int = 0,
        width: Int = 360,
        height: Int = 156
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(2f, 2f, width - 2f, height - 2f)
        val radius = 32f

        val alpha = ((settings.bgOpacity.coerceIn(0, 100) / 100f) * 255f).toInt()
        val baseR = Color.red(settings.bgColor)
        val baseG = Color.green(settings.bgColor)
        val baseB = Color.blue(settings.bgColor)
        val accentR = Color.red(settings.tabColor)
        val accentG = Color.green(settings.tabColor)
        val accentB = Color.blue(settings.tabColor)

        val baseColor = Color.argb(alpha, baseR, baseG, baseB)
        val darkColor = Color.argb(
            alpha,
            (baseR * 0.45f).toInt(),
            (baseG * 0.45f).toInt(),
            (baseB * 0.45f).toInt()
        )
        val lightColor = Color.argb(
            alpha,
            (baseR + 24).coerceAtMost(255),
            (baseG + 24).coerceAtMost(255),
            (baseB + 32).coerceAtMost(255)
        )

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val phase = frameIndex % 3

        when (settings.backgroundStyle) {
            BackgroundStyle.SOLID_COLOR -> {
                bgPaint.color = baseColor
                canvas.drawRoundRect(rect, radius, radius, bgPaint)
            }

            BackgroundStyle.LIQUID_GLASS_STATIC, BackgroundStyle.LIQUID_GLASS_ANIM -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(lightColor, baseColor, darkColor),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, radius, radius, bgPaint)

                // Верхний стеклянный блик
                val sheenRect = RectF(6f, 4f, width - 6f, height * 0.48f)
                val sheenAlpha = ((alpha / 255f) * 48f).toInt()
                val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, sheenRect.top, 0f, sheenRect.bottom,
                        Color.argb(sheenAlpha, 255, 255, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(sheenRect, radius - 4f, radius - 4f, sheenPaint)

                if (settings.backgroundStyle == BackgroundStyle.LIQUID_GLASS_ANIM) {
                    val cx = width * (0.2f + 0.3f * phase)
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            cx, height * 0.25f, width * 0.42f,
                            Color.argb(((alpha / 255f) * 56f).toInt(), accentR, accentG, accentB),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRoundRect(rect, radius, radius, glowPaint)
                }
            }

            BackgroundStyle.BLUR -> {
                val frosted = Color.argb((alpha * 0.72f).toInt(), baseR, baseG, baseB)
                bgPaint.color = frosted
                canvas.drawRoundRect(rect, radius, radius, bgPaint)

                val frostLayer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        Color.argb(38, 255, 255, 255),
                        Color.argb(14, 200, 215, 255),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(rect, radius, radius, frostLayer)
            }

            BackgroundStyle.LIGHT_SWEEP -> {
                bgPaint.color = Color.argb(alpha, 3, 4, 7)
                canvas.drawRoundRect(rect, radius, radius, bgPaint)

                val sweepX = width * (0.18f + 0.32f * phase)
                val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        sweepX - 95f, 0f, sweepX + 95f, height.toFloat(),
                        intArrayOf(
                            Color.TRANSPARENT,
                            Color.argb(85, 255, 255, 255),
                            Color.argb(42, accentR, accentG, accentB),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.45f, 0.65f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(rect, radius, radius, beamPaint)
            }

            BackgroundStyle.CYBER_GRID -> {
                bgPaint.color = baseColor
                canvas.drawRoundRect(rect, radius, radius, bgPaint)
                val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(36, accentR, accentG, accentB)
                    strokeWidth = 1.2f
                }
                var x = 24f
                while (x < width) {
                    canvas.drawLine(x, 8f, x, height - 8f, gridPaint)
                    x += 26f
                }
                var y = 24f
                while (y < height) {
                    canvas.drawLine(8f, y, width - 8f, y, gridPaint)
                    y += 26f
                }
            }

            BackgroundStyle.AURORA_GLOW -> {
                bgPaint.color = Color.argb(alpha, 5, 6, 11)
                canvas.drawRoundRect(rect, radius, radius, bgPaint)
                val g1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.18f, height * 0.2f, width * 0.55f,
                        Color.argb(115, accentR, accentG, accentB),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                val g2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.85f, height * 0.85f, width * 0.45f,
                        Color.argb(95, (255 - accentR / 2).coerceIn(0, 255), accentG, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(rect, radius, radius, g1)
                canvas.drawRoundRect(rect, radius, radius, g2)
            }
        }

        // Обводка стекла или неоновая рамка
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (settings.iconStyle == IconStyle.NEON_RING) 3.5f else 1.8f
            color = if (settings.iconStyle == IconStyle.NEON_RING) {
                Color.argb(210, accentR, accentG, accentB)
            } else {
                Color.argb(65, 255, 255, 255)
            }
        }
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
        return bmp
    }
}
