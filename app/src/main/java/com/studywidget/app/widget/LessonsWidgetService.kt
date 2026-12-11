package com.studywidget.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.studywidget.app.R
import com.studywidget.app.data.AppearanceRepository
import com.studywidget.app.data.AppearanceSettings
import com.studywidget.app.data.ScheduleRepository
import com.studywidget.app.model.Lesson

class LessonsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return LessonsRemoteViewsFactory(applicationContext)
    }
}

private class LessonsRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var lessons: List<Lesson> = emptyList()
    private var settings: AppearanceSettings = AppearanceSettings()

    override fun onCreate() = loadData()
    override fun onDataSetChanged() = loadData()

    private fun loadData() {
        settings = AppearanceRepository(context).load()
        lessons = ScheduleRepository(context).getWidgetState(settings).upcomingLessons
    }

    override fun onDestroy() {
        lessons = emptyList()
    }

    override fun getCount(): Int = lessons.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_lesson_item)
        if (position in lessons.indices) {
            val lesson = lessons[position]
            val subColor = Color.argb(
                170,
                Color.red(settings.fontColor),
                Color.green(settings.fontColor),
                Color.blue(settings.fontColor)
            )
            views.setTextViewText(
                R.id.tvItemTitle,
                lesson.displayTitle(settings.numberingMode, settings.iconStyle)
            )
            views.setTextColor(R.id.tvItemTitle, settings.fontColor)
            views.setTextViewText(R.id.tvItemTime, lesson.timeRange())
            views.setTextColor(R.id.tvItemTime, subColor)
            views.setOnClickFillInIntent(R.id.itemRoot, Intent())
        }
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}
