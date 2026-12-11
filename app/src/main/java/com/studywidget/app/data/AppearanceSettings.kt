package com.studywidget.app.data

import android.content.Context
import android.graphics.Color
import com.google.gson.Gson

enum class NumberingMode(val label: String) {
    NUMBERS("Цифры (1. Урок)"),
    DOTS("Точки (• Урок)")
}

enum class BackgroundStyle(val label: String, val subtitle: String) {
    LIQUID_GLASS_ANIM("Жидкое стекло (анимация)", "Плавный перелив и блики стекла"),
    LIQUID_GLASS_STATIC("Жидкое стекло (статика)", "Глубокое тёмное стекло с бликом"),
    BLUR("Блюр", "Мягкий матовый полупрозрачный эффект"),
    LIGHT_SWEEP("Свет по чёрному", "Луч света скользит по чёрному фону"),
    SOLID_COLOR("Без фона (просто цвет)", "Чистая заливка выбранным цветом"),
    CYBER_GRID("Кибер-сетка", "Тёмное стекло с тонкой геометрической сеткой"),
    AURORA_GLOW("Аврора", "Глубокий чёрный с мягким свечением акцента")
}

enum class IconStyle(val label: String, val subtitle: String) {
    NONE("Без значков", "Чистый минималистичный текст"),
    STATUS_DOT("Точка статуса", "Светящийся индикатор рядом со статусом"),
    SUBJECT_ICONS("Значки предметов", "Символы у каждого предмета (∑, ⌘, ✎)"),
    NEON_RING("Неоновая рамка", "Светящийся акцентный контур карточки")
}

enum class PetType(val label: String) {
    CLAWD("Claude Code"),
    ZOMBIE("Мини Зомби"),
    SKELETON("Мини Скелет"),
    NONE("Без питомца")
}

enum class AnimationPreset(val label: String, val blurStrength: Float, val durationMs: Long) {
    MOTION_BLUR_SMOOTH("Motion Blur (Плавный)", 14f, 340L),
    MOTION_BLUR_SNAP("Быстрый импульс", 20f, 200L),
    SPRING_SOFT("Мягкий пружинный", 8f, 420L)
}

data class AppearanceSettings(
    val fontColor: Int = Color.parseColor("#FFFFFFFF"),
    val bgColor: Int = Color.parseColor("#FF0B0D14"),
    val tabColor: Int = Color.parseColor("#FF4A8BFF"),
    val bgOpacity: Int = 88,
    val numberingMode: NumberingMode = NumberingMode.NUMBERS,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.LIQUID_GLASS_ANIM,
    val iconStyle: IconStyle = IconStyle.STATUS_DOT,
    val selectedPet: PetType = PetType.CLAWD,
    val animationsMasterEnabled: Boolean = true,
    val animTabTransitions: Boolean = true,
    val animLessonAddRemove: Boolean = true,
    val animScheduleScroll: Boolean = true,
    val animUiElements: Boolean = true,
    val animWidgetMotion: Boolean = true,
    val animationPreset: AnimationPreset = AnimationPreset.MOTION_BLUR_SMOOTH
) {
    fun tabAnimActive(): Boolean = animationsMasterEnabled && animTabTransitions
    fun lessonAnimActive(): Boolean = animationsMasterEnabled && animLessonAddRemove
    fun scrollAnimActive(): Boolean = animationsMasterEnabled && animScheduleScroll
    fun uiAnimActive(): Boolean = animationsMasterEnabled && animUiElements
    fun widgetAnimActive(): Boolean = animationsMasterEnabled && animWidgetMotion
}

class AppearanceRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun load(): AppearanceSettings {
        val json = prefs.getString(KEY_SETTINGS, null) ?: return AppearanceSettings()
        return try {
            gson.fromJson(json, AppearanceSettings::class.java) ?: AppearanceSettings()
        } catch (_: Exception) {
            AppearanceSettings()
        }
    }

    fun save(settings: AppearanceSettings) {
        prefs.edit().putString(KEY_SETTINGS, gson.toJson(settings)).apply()
    }

    companion object {
        private const val PREFS_NAME = "study_glass_appearance"
        private const val KEY_SETTINGS = "settings_json_v2"
    }
}
