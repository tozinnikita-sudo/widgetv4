package com.studywidget.app.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class RgbColorPickerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var hue = 220f
    private var sat = 0.7f
    private var value = 0.9f

    private val svRect = RectF()
    private val hueRect = RectF()

    private val svPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val huePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = Color.parseColor("#44FFFFFF")
    }
    private val cursorOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.WHITE
    }
    private val cursorInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.BLACK
    }

    private var activeTarget = 0 // 1 = SV square, 2 = Hue bar
    var onColorChanged: ((Int) -> Unit)? = null

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    fun setColor(color: Int) {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        rebuildSvShader()
        invalidate()
    }

    fun getCurrentColor(): Int = Color.HSVToColor(255, floatArrayOf(hue, sat, value))

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val pad = 16f
        val hueHeight = 46f
        val gap = 22f
        svRect.set(pad, pad, w - pad, (h - pad - hueHeight - gap).coerceAtLeast(pad + 80f))
        hueRect.set(pad, svRect.bottom + gap, w - pad, h - pad)

        val rainbow = intArrayOf(
            Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
        )
        huePaint.shader = LinearGradient(
            hueRect.left, hueRect.top, hueRect.right, hueRect.top,
            rainbow, null, Shader.TileMode.CLAMP
        )
        rebuildSvShader()
    }

    private fun rebuildSvShader() {
        if (svRect.width() <= 0f) return
        val hueColor = Color.HSVToColor(floatArrayOf(hue, 1f, 1f))
        val satShader = LinearGradient(
            svRect.left, svRect.top, svRect.right, svRect.top,
            Color.WHITE, hueColor, Shader.TileMode.CLAMP
        )
        val valShader = LinearGradient(
            svRect.left, svRect.top, svRect.left, svRect.bottom,
            Color.WHITE, Color.BLACK, Shader.TileMode.CLAMP
        )
        svPaint.shader = ComposeShader(satShader, valShader, PorterDuff.Mode.MULTIPLY)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // SV Palette
        canvas.drawRoundRect(svRect, 26f, 26f, svPaint)
        canvas.drawRoundRect(svRect, 26f, 26f, borderPaint)

        // Dot cursor in SV Palette
        val cx = svRect.left + sat * svRect.width()
        val cy = svRect.top + (1f - value) * svRect.height()
        cursorInnerPaint.color = getCurrentColor()
        canvas.drawCircle(cx, cy, 16f, cursorInnerPaint)
        canvas.drawCircle(cx, cy, 16f, cursorOuterPaint)

        // Hue Rainbow Bar
        canvas.drawRoundRect(hueRect, 23f, 23f, huePaint)
        canvas.drawRoundRect(hueRect, 23f, 23f, borderPaint)

        // Dot cursor on Hue Bar
        val hx = hueRect.left + (hue / 360f) * hueRect.width()
        val hy = hueRect.centerY()
        cursorInnerPaint.color = Color.HSVToColor(floatArrayOf(hue, 1f, 1f))
        canvas.drawCircle(hx, hy, 15f, cursorInnerPaint)
        canvas.drawCircle(hx, hy, 15f, cursorOuterPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                activeTarget = when {
                    event.y >= hueRect.top - 16f -> 2
                    else -> 1
                }
                updateFromTouch(event.x, event.y)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                updateFromTouch(event.x, event.y)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                activeTarget = 0
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun updateFromTouch(x: Float, y: Float) {
        if (activeTarget == 1 && svRect.width() > 0f && svRect.height() > 0f) {
            sat = ((x - svRect.left) / svRect.width()).coerceIn(0f, 1f)
            value = (1f - (y - svRect.top) / svRect.height()).coerceIn(0f, 1f)
            invalidate()
            onColorChanged?.invoke(getCurrentColor())
        } else if (activeTarget == 2 && hueRect.width() > 0f) {
            hue = (((x - hueRect.left) / hueRect.width()).coerceIn(0f, 1f)) * 360f
            rebuildSvShader()
            invalidate()
            onColorChanged?.invoke(getCurrentColor())
        }
    }
}
