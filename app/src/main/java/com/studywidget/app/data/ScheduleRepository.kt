package com.studywidget.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.studywidget.app.model.Lesson
import java.util.Calendar

data class WidgetState(
    val badge: String,
    val title: String,
    val timeRange: String,
    val targetTimeMillis: Long?,
    val upcomingLessons: List<Lesson>,
    val rightHeader: String,
    val isLiveLesson: Boolean
)

class ScheduleRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    init {
        if (!prefs.getBoolean(KEY_INITIALIZED_V2, false)) {
            seedDiarySchedule()
            prefs.edit().putBoolean(KEY_INITIALIZED_V2, true).apply()
        }
    }

    fun getLessonsForDay(dayOfWeek: Int): MutableList<Lesson> {
        val json = prefs.getString(dayKey(dayOfWeek), null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Lesson>>() {}.type
        val list: MutableList<Lesson> = try {
            gson.fromJson(json, type) ?: mutableListOf()
        } catch (_: Exception) {
            mutableListOf()
        }
        return list.sortedBy { it.startMinutes() }.toMutableList()
    }

    fun saveLessonsForDay(dayOfWeek: Int, lessons: List<Lesson>) {
        val sorted = lessons.sortedBy { it.startMinutes() }
        prefs.edit().putString(dayKey(dayOfWeek), gson.toJson(sorted)).apply()
    }

    fun getWidgetState(
        settings: AppearanceSettings = AppearanceSettings(),
        now: Calendar = Calendar.getInstance()
    ): WidgetState {
        val todayDow = now.get(Calendar.DAY_OF_WEEK)
        val todayLessons = getLessonsForDay(todayDow)
        val nowMillis = now.timeInMillis

        val currentLesson = todayLessons.firstOrNull { lesson ->
            val startMs = millisForToday(now, lesson.startMinutes())
            val endMs = millisForToday(now, lesson.endMinutes())
            nowMillis in startMs until endMs
        }

        if (currentLesson != null) {
            val endMs = millisForToday(now, currentLesson.endMinutes())
            val upcoming = todayLessons.filter { it.startMinutes() > currentLesson.startMinutes() }
            return WidgetState(
                badge = "СЕЙЧАС",
                title = currentLesson.displayTitle(settings.numberingMode, settings.iconStyle),
                timeRange = currentLesson.timeRange(),
                targetTimeMillis = endMs,
                upcomingLessons = upcoming,
                rightHeader = "ДАЛЕЕ",
                isLiveLesson = true
            )
        }

        val nextLesson = todayLessons.firstOrNull { lesson ->
            millisForToday(now, lesson.startMinutes()) > nowMillis
        }

        if (nextLesson != null) {
            val startMs = millisForToday(now, nextLesson.startMinutes())
            val hasStartedDay = todayLessons.any { millisForToday(now, it.endMinutes()) <= nowMillis }
            val upcoming = todayLessons.filter { it.startMinutes() >= nextLesson.startMinutes() }
            return WidgetState(
                badge = if (hasStartedDay) "ПЕРЕМЕНА" else "СКОРО",
                title = if (hasStartedDay) "Перемена" else nextLesson.displayTitle(settings.numberingMode, settings.iconStyle),
                timeRange = "Далее: ${nextLesson.timeRange()}",
                targetTimeMillis = startMs,
                upcomingLessons = upcoming,
                rightHeader = "ДАЛЕЕ",
                isLiveLesson = false
            )
        }

        val tomorrow = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowLessons = getLessonsForDay(tomorrow.get(Calendar.DAY_OF_WEEK))

        return WidgetState(
            badge = "ОТДЫХ",
            title = "Уроки окончены",
            timeRange = if (tomorrowLessons.isNotEmpty()) "Завтра: ${tomorrowLessons.size} ур." else "Нет уроков",
            targetTimeMillis = null,
            upcomingLessons = tomorrowLessons,
            rightHeader = "ЗАВТРА",
            isLiveLesson = false
        )
    }

    private fun millisForToday(now: Calendar, totalMinutes: Int): Long {
        return (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, totalMinutes / 60)
            set(Calendar.MINUTE, totalMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun dayKey(dayOfWeek: Int) = "day_$dayOfWeek"

    private fun seedDiarySchedule() {
        // Расписание по скриншотам электронного дневника (diary.e-schools.by)
        saveLessonsForDay(
            Calendar.MONDAY,
            listOf(
                Lesson(number = 1, subject = "Трудовое обучение", startTime = "09:00", endTime = "09:45"),
                Lesson(number = 2, subject = "Трудовое обучение", startTime = "10:00", endTime = "10:45"),
                Lesson(number = 3, subject = "Математика", startTime = "11:00", endTime = "11:45"),
                Lesson(number = 4, subject = "Беларуская літаратура", startTime = "12:00", endTime = "12:45"),
                Lesson(number = 5, subject = "Беларуская мова", startTime = "13:00", endTime = "13:45"),
                Lesson(number = 6, subject = "Биология", startTime = "14:00", endTime = "14:45")
            )
        )

        saveLessonsForDay(
            Calendar.TUESDAY,
            listOf(
                Lesson(number = 0, subject = "Классный час", startTime = "08:30", endTime = "08:50"),
                Lesson(number = 1, subject = "Математика", startTime = "09:00", endTime = "09:45"),
                Lesson(number = 2, subject = "Русский язык", startTime = "10:00", endTime = "10:45"),
                Lesson(number = 3, subject = "Беларуская літаратура", startTime = "11:00", endTime = "11:45"),
                Lesson(number = 4, subject = "Английский язык", startTime = "12:00", endTime = "12:45"),
                Lesson(number = 5, subject = "Всемирная история", startTime = "13:00", endTime = "13:45"),
                Lesson(number = 6, subject = "Физическая культура и здоровье", startTime = "14:00", endTime = "14:45")
            )
        )

        saveLessonsForDay(
            Calendar.WEDNESDAY,
            listOf(
                Lesson(number = 1, subject = "Русский язык", startTime = "09:00", endTime = "09:45"),
                Lesson(number = 2, subject = "Русская литература", startTime = "10:00", endTime = "10:45"),
                Lesson(number = 3, subject = "Беларуская мова", startTime = "11:00", endTime = "11:45"),
                Lesson(number = 4, subject = "Искусство", startTime = "12:00", endTime = "12:45"),
                Lesson(number = 5, subject = "Математика", startTime = "13:00", endTime = "13:45")
            )
        )

        saveLessonsForDay(
            Calendar.THURSDAY,
            listOf(
                Lesson(number = 0, subject = "Информационный час", startTime = "08:30", endTime = "08:50"),
                Lesson(number = 1, subject = "Беларуская мова", startTime = "09:00", endTime = "09:45"),
                Lesson(number = 2, subject = "Английский язык", startTime = "10:00", endTime = "10:45"),
                Lesson(number = 3, subject = "Математика", startTime = "11:00", endTime = "11:45"),
                Lesson(number = 4, subject = "Русская литература", startTime = "12:00", endTime = "12:45"),
                Lesson(number = 5, subject = "История Беларуси", startTime = "13:00", endTime = "13:45"),
                Lesson(number = 6, subject = "Физическая культура и здоровье", startTime = "14:00", endTime = "14:45")
            )
        )

        saveLessonsForDay(
            Calendar.FRIDAY,
            listOf(
                Lesson(number = 1, subject = "Информатика", startTime = "09:00", endTime = "09:45"),
                Lesson(number = 2, subject = "География", startTime = "10:00", endTime = "10:45"),
                Lesson(number = 3, subject = "Русский язык", startTime = "11:00", endTime = "11:45"),
                Lesson(number = 4, subject = "Английский язык", startTime = "12:00", endTime = "12:45"),
                Lesson(number = 5, subject = "Физическая культура и здоровье", startTime = "13:00", endTime = "13:45"),
                Lesson(number = 6, subject = "Математика", startTime = "14:00", endTime = "14:45")
            )
        )

        saveLessonsForDay(Calendar.SATURDAY, emptyList())
        saveLessonsForDay(Calendar.SUNDAY, emptyList())
    }

    companion object {
        private const val PREFS_NAME = "study_glass_schedule"
        private const val KEY_INITIALIZED_V2 = "initialized_v2_diary"
    }
}
