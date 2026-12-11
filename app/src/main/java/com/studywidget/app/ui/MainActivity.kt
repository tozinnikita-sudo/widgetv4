package com.studywidget.app.ui

import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.studywidget.app.R
import com.studywidget.app.data.AppearanceRepository
import com.studywidget.app.data.AppearanceSettings
import com.studywidget.app.ui.anim.MotionBlurPageTransformer
import com.studywidget.app.widget.StudyWidgetProvider

class MainActivity : AppCompatActivity() {

    private lateinit var appearanceRepo: AppearanceRepository
    private lateinit var viewPager: ViewPager2
    private lateinit var tvTabSchedule: TextView
    private lateinit var tvTabAppearance: TextView

    private val scheduleFragment = ScheduleFragment()
    private val appearanceFragment = AppearanceFragment()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        appearanceRepo = AppearanceRepository(this)
        viewPager = findViewById(R.id.mainViewPager)
        tvTabSchedule = findViewById(R.id.tvMainTabSchedule)
        tvTabAppearance = findViewById(R.id.tvMainTabAppearance)

        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = 2
            override fun createFragment(position: Int): Fragment {
                return if (position == 0) scheduleFragment else appearanceFragment
            }
        }
        viewPager.offscreenPageLimit = 2
        viewPager.setPageTransformer(MotionBlurPageTransformer { appearanceRepo.load() })

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateMainTabsUI(position)
            }
        })

        tvTabSchedule.setOnClickListener { viewPager.setCurrentItem(0, true) }
        tvTabAppearance.setOnClickListener { viewPager.setCurrentItem(1, true) }

        findViewById<Button>(R.id.btnRefreshWidget).setOnClickListener {
            StudyWidgetProvider.updateAllWidgets(this)
            Toast.makeText(this, "Виджет обновлён", Toast.LENGTH_SHORT).show()
        }

        updateMainTabsUI(0)
    }

    fun onAppearanceUpdated(settings: AppearanceSettings) {
        updateMainTabsUI(viewPager.currentItem)
        scheduleFragment.refreshAppearance()
    }

    private fun updateMainTabsUI(selectedPos: Int) {
        val settings = appearanceRepo.load()
        if (selectedPos == 0) {
            tvTabSchedule.setBackgroundResource(R.drawable.bg_tab_pill_active)
            tvTabSchedule.setTextColor(Color.WHITE)
            tvTabAppearance.setBackgroundColor(Color.TRANSPARENT)
            tvTabAppearance.setTextColor(Color.parseColor("#8E99AD"))
        } else {
            tvTabAppearance.setBackgroundResource(R.drawable.bg_tab_pill_active)
            tvTabAppearance.setTextColor(Color.WHITE)
            tvTabSchedule.setBackgroundColor(Color.TRANSPARENT)
            tvTabSchedule.setTextColor(Color.parseColor("#8E99AD"))
        }
        findViewById<TextView>(R.id.tvSwipeHint).setTextColor(
            Color.argb(
                140,
                Color.red(settings.fontColor),
                Color.green(settings.fontColor),
                Color.blue(settings.fontColor)
            )
        )
    }
}
