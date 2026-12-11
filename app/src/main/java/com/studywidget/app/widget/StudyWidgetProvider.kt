package com.studywidget.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.studywidget.app.R
import com.studywidget.app.data.AppearanceRepository
import com.studywidget.app.data.BackgroundStyle
import com.studywidget.app.data.IconStyle
import com.studywidget.app.data.PetType
import com.studywidget.app.data.ScheduleRepository
import com.studywidget.app.ui.MainActivity
import java.util.Calendar

class StudyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateSingleWidgetSafe(context, appWidgetManager, widgetId)
        }
        scheduleNextRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TICK,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                updateAllWidgets(context)
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(tickPendingIntent(context))
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val ACTION_WIDGET_TICK = "com.studywidget.app.ACTION_WIDGET_TICK"
        private const val ONE_HOUR_MS = 3_600_000L
        private const val TEN_HOURS_MS = 36_000_000L

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, StudyWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            for (id in ids) {
                updateSingleWidgetSafe(context, manager, id)
            }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.lvUpcomingLessons)
            scheduleNextRefresh(context)
        }

        private fun updateSingleWidgetSafe(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            try {
                updateSingleWidget(context, appWidgetManager, appWidgetId)
            } catch (_: Throwable) {
                val fallback = RemoteViews(context.packageName, R.layout.widget_study)
                appWidgetManager.updateAppWidget(appWidgetId, fallback)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val settings = AppearanceRepository(context).load()
            val state = ScheduleRepository(context).getWidgetState(settings)
            val views = RemoteViews(context.packageName, R.layout.widget_study)

            // 1. Фон виджета (компактные Bitmap 220x100 для безопасного Binder IPC)
            val isAnimatedBg = settings.widgetAnimActive() && (
                settings.backgroundStyle == BackgroundStyle.LIQUID_GLASS_ANIM ||
                    settings.backgroundStyle == BackgroundStyle.LIGHT_SWEEP
                )
            if (isAnimatedBg) {
                views.setViewVisibility(R.id.ivWidgetBgStatic, View.GONE)
                views.setViewVisibility(R.id.vfWidgetBgAnim, View.VISIBLE)
                views.setImageViewBitmap(
                    R.id.ivBgFrame0,
                    WidgetBackgroundRenderer.renderBackgroundFrame(settings, 0, 220, 100)
                )
                views.setImageViewBitmap(
                    R.id.ivBgFrame1,
                    WidgetBackgroundRenderer.renderBackgroundFrame(settings, 1, 220, 100)
                )
                views.setImageViewBitmap(
                    R.id.ivBgFrame2,
                    WidgetBackgroundRenderer.renderBackgroundFrame(settings, 2, 220, 100)
                )
            } else {
                views.setViewVisibility(R.id.vfWidgetBgAnim, View.GONE)
                views.setViewVisibility(R.id.ivWidgetBgStatic, View.VISIBLE)
                views.setImageViewBitmap(
                    R.id.ivWidgetBgStatic,
                    WidgetBackgroundRenderer.renderBackgroundFrame(settings, 0, 260, 118)
                )
            }

            // 2. Тексты и цвета шрифта
            val secondaryFont = Color.argb(
                180,
                Color.red(settings.fontColor),
                Color.green(settings.fontColor),
                Color.blue(settings.fontColor)
            )
            val badgeText = if (settings.iconStyle == IconStyle.STATUS_DOT) {
                "● ${state.badge}"
            } else {
                state.badge
            }

            views.setTextViewText(R.id.tvStatusBadge, badgeText)
            views.setTextColor(
                R.id.tvStatusBadge,
                if (settings.iconStyle == IconStyle.STATUS_DOT) settings.tabColor else secondaryFont
            )
            views.setTextViewText(R.id.tvCurrentLesson, state.title)
            views.setTextColor(R.id.tvCurrentLesson, settings.fontColor)
            views.setTextViewText(R.id.tvLessonTime, state.timeRange)
            views.setTextColor(R.id.tvLessonTime, secondaryFont)
            views.setTextViewText(R.id.tvRightHeader, state.rightHeader)
            views.setTextColor(R.id.tvRightHeader, secondaryFont)
            views.setTextColor(R.id.chronometerCountdown, settings.fontColor)
            views.setTextColor(R.id.tvCountdownStatic, secondaryFont)

            // 3. Таймер обратного отсчёта ЧЧ:ММ:СС
            if (state.targetTimeMillis != null) {
                val remainingMs = (state.targetTimeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                val base = SystemClock.elapsedRealtime() + remainingMs
                val format = when {
                    remainingMs < ONE_HOUR_MS -> "00:%s"
                    remainingMs < TEN_HOURS_MS -> "0%s"
                    else -> "%s"
                }
                views.setViewVisibility(R.id.chronometerCountdown, View.VISIBLE)
                views.setViewVisibility(R.id.tvCountdownStatic, View.GONE)
                views.setChronometerCountDown(R.id.chronometerCountdown, true)
                views.setChronometer(R.id.chronometerCountdown, base, format, true)
            } else {
                views.setChronometer(R.id.chronometerCountdown, SystemClock.elapsedRealtime(), "00:00:00", false)
                views.setViewVisibility(R.id.chronometerCountdown, View.GONE)
                views.setViewVisibility(R.id.tvCountdownStatic, View.VISIBLE)
                views.setTextViewText(R.id.tvCountdownStatic, "00:00:00")
            }

            // 4. Питомец справа от 2-го окна
            if (settings.selectedPet == PetType.NONE) {
                views.setViewVisibility(R.id.petPanel, View.GONE)
            } else {
                views.setViewVisibility(R.id.petPanel, View.VISIBLE)
                val (frame0, frame1) = when (settings.selectedPet) {
                    PetType.CLAWD -> R.drawable.pet_clawd_0 to R.drawable.pet_clawd_1
                    PetType.ZOMBIE -> R.drawable.pet_zombie_0 to R.drawable.pet_zombie_1
                    PetType.SKELETON -> R.drawable.pet_skeleton_0 to R.drawable.pet_skeleton_1
                    PetType.NONE -> R.drawable.pet_clawd_0 to R.drawable.pet_clawd_1
                }
                if (settings.widgetAnimActive()) {
                    views.setViewVisibility(R.id.ivPetStatic, View.GONE)
                    views.setViewVisibility(R.id.vfPetAnim, View.VISIBLE)
                    views.setImageViewResource(R.id.ivPetFrame0, frame0)
                    views.setImageViewResource(R.id.ivPetFrame1, frame1)
                } else {
                    views.setViewVisibility(R.id.vfPetAnim, View.GONE)
                    views.setViewVisibility(R.id.ivPetStatic, View.VISIBLE)
                    views.setImageViewResource(R.id.ivPetStatic, frame0)
                }
            }

            // 5. Прокручиваемый список следующих уроков (2-е окно)
            val serviceIntent = Intent(context, LessonsWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.lvUpcomingLessons, serviceIntent)
            views.setEmptyView(R.id.lvUpcomingLessons, R.id.tvEmptyUpcoming)

            // Открытие приложения при клике (отдельный FLAG_MUTABLE для шаблона списка)
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val templateFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val listTemplatePendingIntent = PendingIntent.getActivity(
                context,
                1,
                Intent(context, MainActivity::class.java),
                templateFlags
            )

            views.setOnClickPendingIntent(R.id.leftPanel, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.petPanel, openAppPendingIntent)
            views.setPendingIntentTemplate(R.id.lvUpcomingLessons, listTemplatePendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun scheduleNextRefresh(context: Context) {
            try {
                val settings = AppearanceRepository(context).load()
                val state = ScheduleRepository(context).getWidgetState(settings)
                val nowMs = System.currentTimeMillis()

                val triggerAtMs = if (state.targetTimeMillis != null) {
                    val remainingMs = state.targetTimeMillis - nowMs
                    if (remainingMs > ONE_HOUR_MS) {
                        state.targetTimeMillis - ONE_HOUR_MS + 500L
                    } else {
                        state.targetTimeMillis + 500L
                    }
                } else {
                    Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 5)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }

                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val pendingIntent = tickPendingIntent(context)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                }
            } catch (_: Throwable) {
            }
        }

        private fun tickPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, StudyWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TICK
            }
            return PendingIntent.getBroadcast(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
