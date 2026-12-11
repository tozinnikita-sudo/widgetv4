package com.studywidget.app.ui.anim

import android.animation.ValueAnimator
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.studywidget.app.data.AppearanceSettings
import kotlin.math.abs
import kotlin.math.min

object MotionBlurUtils {

    fun setBlur(view: View, blurX: Float, blurY: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val rx = blurX.coerceIn(0f, 32f)
            val ry = blurY.coerceIn(0f, 32f)
            if (rx < 0.5f && ry < 0.5f) {
                view.setRenderEffect(null)
            } else {
                view.setRenderEffect(
                    RenderEffect.createBlurEffect(
                        rx.coerceAtLeast(0.1f),
                        ry.coerceAtLeast(0.1f),
                        Shader.TileMode.CLAMP
                    )
                )
            }
        }
    }

    fun clearBlur(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.setRenderEffect(null)
        }
    }

    fun animateViewReveal(view: View, settings: AppearanceSettings, fromRight: Boolean = true) {
        if (!settings.uiAnimActive()) {
            clearBlur(view)
            view.alpha = 1f
            view.translationX = 0f
            view.scaleX = 1f
            view.scaleY = 1f
            return
        }
        val dir = if (fromRight) 1f else -1f
        val maxBlur = settings.animationPreset.blurStrength
        val duration = settings.animationPreset.durationMs

        view.alpha = 0f
        view.translationX = 48f * dir
        view.scaleX = 0.96f
        view.scaleY = 0.96f

        ValueAnimator.ofFloat(1f, 0f).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator(2.2f)
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                view.translationX = 48f * dir * t
                view.alpha = 1f - t * 0.85f
                val sc = 1f - 0.04f * t
                view.scaleX = sc
                view.scaleY = sc
                setBlur(view, maxBlur * t, 0.5f * t)
            }
            start()
        }
    }

    fun animateDialogPopIn(view: View, settings: AppearanceSettings) {
        if (!settings.uiAnimActive()) {
            clearBlur(view)
            view.alpha = 1f
            view.scaleX = 1f
            view.scaleY = 1f
            return
        }
        val maxBlur = settings.animationPreset.blurStrength * 0.9f
        val duration = settings.animationPreset.durationMs

        ValueAnimator.ofFloat(1f, 0f).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator(2.5f)
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                view.alpha = 1f - t
                val scale = 1f - 0.08f * t
                view.scaleX = scale
                view.scaleY = scale
                view.translationY = 32f * t
                setBlur(view, maxBlur * t * 0.4f, maxBlur * t)
            }
            start()
        }
    }
}

class MotionBlurPageTransformer(
    private val settingsProvider: () -> AppearanceSettings
) : ViewPager2.PageTransformer {

    override fun transformPage(page: View, position: Float) {
        val settings = settingsProvider()
        val absPos = abs(position).coerceIn(0f, 1f)

        if (!settings.tabAnimActive()) {
            MotionBlurUtils.clearBlur(page)
            page.alpha = 1f
            page.scaleX = 1f
            page.scaleY = 1f
            page.translationX = 0f
            return
        }

        val strength = settings.animationPreset.blurStrength
        val blurX = absPos * strength * 1.15f
        MotionBlurUtils.setBlur(page, blurX, 0f)

        page.alpha = 1f - absPos * 0.35f
        val scale = 1f - absPos * 0.05f
        page.scaleX = scale
        page.scaleY = scale
    }
}

class MotionBlurScrollListener(
    private val settingsProvider: () -> AppearanceSettings
) : RecyclerView.OnScrollListener() {

    private var currentBlur = 0f

    override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
        val settings = settingsProvider()
        if (!settings.scrollAnimActive()) {
            if (currentBlur > 0f) {
                currentBlur = 0f
                MotionBlurUtils.clearBlur(recyclerView)
            }
            return
        }
        val maxBlur = settings.animationPreset.blurStrength * 0.55f
        val target = min(maxBlur, abs(dy) * 0.14f)
        currentBlur = currentBlur * 0.6f + target * 0.4f
        MotionBlurUtils.setBlur(recyclerView, 0f, currentBlur)
    }

    override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
            currentBlur = 0f
            MotionBlurUtils.clearBlur(recyclerView)
        }
    }
}

class MotionBlurItemAnimator(
    private val settingsProvider: () -> AppearanceSettings
) : DefaultItemAnimator() {

    override fun animateAdd(holder: RecyclerView.ViewHolder): Boolean {
        val settings = settingsProvider()
        if (!settings.lessonAnimActive()) {
            MotionBlurUtils.clearBlur(holder.itemView)
            dispatchAddFinished(holder)
            return false
        }
        val v = holder.itemView
        val blur = settings.animationPreset.blurStrength
        val dur = settings.animationPreset.durationMs

        v.alpha = 0f
        v.translationX = -90f
        ValueAnimator.ofFloat(1f, 0f).apply {
            duration = dur
            interpolator = DecelerateInterpolator(2.2f)
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                v.translationX = -90f * t
                v.alpha = 1f - t
                MotionBlurUtils.setBlur(v, blur * t, 0f)
                if (t == 0f) {
                    MotionBlurUtils.clearBlur(v)
                    dispatchAddFinished(holder)
                }
            }
            start()
        }
        return true
    }

    override fun animateRemove(holder: RecyclerView.ViewHolder): Boolean {
        val settings = settingsProvider()
        if (!settings.lessonAnimActive()) {
            MotionBlurUtils.clearBlur(holder.itemView)
            dispatchRemoveFinished(holder)
            return false
        }
        val v = holder.itemView
        val blur = settings.animationPreset.blurStrength
        val dur = (settings.animationPreset.durationMs * 0.85f).toLong()

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = dur
            interpolator = DecelerateInterpolator(2f)
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                v.translationX = 110f * t
                v.alpha = 1f - t
                MotionBlurUtils.setBlur(v, blur * t, 0f)
                if (t == 1f) {
                    v.translationX = 0f
                    v.alpha = 1f
                    MotionBlurUtils.clearBlur(v)
                    dispatchRemoveFinished(holder)
                }
            }
            start()
        }
        return true
    }
}
