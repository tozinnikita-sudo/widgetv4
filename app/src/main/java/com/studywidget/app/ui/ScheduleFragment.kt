package com.studywidget.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.studywidget.app.R
import com.studywidget.app.data.AppearanceRepository
import com.studywidget.app.data.ScheduleRepository
import com.studywidget.app.model.Lesson
import com.studywidget.app.ui.anim.MotionBlurItemAnimator
import com.studywidget.app.ui.anim.MotionBlurScrollListener
import com.studywidget.app.ui.anim.MotionBlurUtils
import com.studywidget.app.ui.dialogs.GlassDialogs
import com.studywidget.app.widget.StudyWidgetProvider
import java.util.Calendar

class ScheduleFragment : Fragment() {

    private lateinit var repository: ScheduleRepository
    private lateinit var appearanceRepo: AppearanceRepository
    private lateinit var adapter: LessonAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var tabDays: TabLayout

    private val dayTabs = listOf(
        Calendar.MONDAY to "Пн",
        Calendar.TUESDAY to "Вт",
        Calendar.WEDNESDAY to "Ср",
        Calendar.THURSDAY to "Чт",
        Calendar.FRIDAY to "Пт",
        Calendar.SATURDAY to "Сб",
        Calendar.SUNDAY to "Вс"
    )

    private var selectedDayOfWeek: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    private var lastTabPosition: Int = 0
    private var currentLessons: MutableList<Lesson> = mutableListOf()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_schedule, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        repository = ScheduleRepository(ctx)
        appearanceRepo = AppearanceRepository(ctx)

        tvEmpty = view.findViewById(R.id.tvEmptyDay)
        recyclerView = view.findViewById(R.id.rvLessons)
        tabDays = view.findViewById(R.id.tabDays)
        tabDays.clipToOutline = true

        adapter = LessonAdapter(
            settingsProvider = { appearanceRepo.load() },
            onEdit = { lesson -> openEditor(lesson) },
            onDelete = { lesson -> confirmDelete(lesson) }
        )

        recyclerView.layoutManager = LinearLayoutManager(ctx)
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = MotionBlurItemAnimator { appearanceRepo.load() }
        recyclerView.addOnScrollListener(MotionBlurScrollListener { appearanceRepo.load() })

        var initialTabIndex = 0
        dayTabs.forEachIndexed { index, (dow, label) ->
            tabDays.addTab(tabDays.newTab().setText(label))
            if (dow == selectedDayOfWeek) initialTabIndex = index
        }
        lastTabPosition = initialTabIndex
        tabDays.getTabAt(initialTabIndex)?.select()

        tabDays.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val fromRight = tab.position >= lastTabPosition
                lastTabPosition = tab.position
                selectedDayOfWeek = dayTabs[tab.position].first
                loadSelectedDay(animate = true, fromRight = fromRight)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        view.findViewById<FloatingActionButton>(R.id.fabAddLesson).setOnClickListener {
            openEditor(null)
        }

        loadSelectedDay(animate = false, fromRight = true)
    }

    fun refreshAppearance() {
        if (!isAdded) return
        val settings = appearanceRepo.load()
        tabDays.setSelectedTabIndicatorColor(settings.tabColor)
        adapter.notifyDataSetChanged()
    }

    private fun loadSelectedDay(animate: Boolean, fromRight: Boolean) {
        currentLessons = repository.getLessonsForDay(selectedDayOfWeek)
        adapter.submitList(currentLessons)
        tvEmpty.visibility = if (currentLessons.isEmpty()) View.VISIBLE else View.GONE
        if (animate) {
            MotionBlurUtils.animateViewReveal(recyclerView, appearanceRepo.load(), fromRight)
        }
    }

    private fun openEditor(existing: Lesson?) {
        val ctx = requireContext()
        val settings = appearanceRepo.load()
        GlassDialogs.showLessonEditorDialog(
            context = ctx,
            settings = settings,
            existing = existing,
            defaultNumber = currentLessons.size + 1
        ) { updated ->
            currentLessons.removeAll { it.id == updated.id }
            currentLessons.add(updated)
            val sorted = currentLessons.sortedBy { it.startMinutes() }.toMutableList()
            currentLessons = sorted
            repository.saveLessonsForDay(selectedDayOfWeek, currentLessons)
            adapter.addOrUpdate(updated, currentLessons)
            tvEmpty.visibility = if (currentLessons.isEmpty()) View.VISIBLE else View.GONE
            StudyWidgetProvider.updateAllWidgets(ctx)
        }
    }

    private fun confirmDelete(lesson: Lesson) {
        val ctx = requireContext()
        val settings = appearanceRepo.load()
        GlassDialogs.showDeleteConfirmDialog(
            context = ctx,
            settings = settings,
            lessonTitle = lesson.displayTitle(settings.numberingMode, settings.iconStyle)
        ) {
            currentLessons.removeAll { it.id == lesson.id }
            repository.saveLessonsForDay(selectedDayOfWeek, currentLessons)
            adapter.removeItem(lesson)
            tvEmpty.visibility = if (currentLessons.isEmpty()) View.VISIBLE else View.GONE
            StudyWidgetProvider.updateAllWidgets(ctx)
        }
    }
}
