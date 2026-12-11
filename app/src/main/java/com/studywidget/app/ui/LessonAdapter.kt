package com.studywidget.app.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.studywidget.app.R
import com.studywidget.app.data.AppearanceSettings
import com.studywidget.app.model.Lesson

class LessonAdapter(
    private val settingsProvider: () -> AppearanceSettings,
    private val onEdit: (Lesson) -> Unit,
    private val onDelete: (Lesson) -> Unit
) : RecyclerView.Adapter<LessonAdapter.LessonViewHolder>() {

    private val items = mutableListOf<Lesson>()

    fun submitList(newItems: List<Lesson>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun addOrUpdate(lesson: Lesson, sortedList: List<Lesson>) {
        val oldIdx = items.indexOfFirst { it.id == lesson.id }
        items.clear()
        items.addAll(sortedList)
        val newIdx = items.indexOfFirst { it.id == lesson.id }
        if (oldIdx == -1 && newIdx != -1) {
            notifyItemInserted(newIdx)
        } else {
            notifyDataSetChanged()
        }
    }

    fun removeItem(lesson: Lesson) {
        val idx = items.indexOfFirst { it.id == lesson.id }
        if (idx != -1) {
            items.removeAt(idx)
            notifyItemRemoved(idx)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LessonViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_lesson_editor, parent, false)
        return LessonViewHolder(view)
    }

    override fun onBindViewHolder(holder: LessonViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class LessonViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvEditorTitle)
        private val tvTime: TextView = itemView.findViewById(R.id.tvEditorTime)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteLesson)

        fun bind(lesson: Lesson) {
            val settings = settingsProvider()
            tvTitle.text = lesson.displayTitle(settings.numberingMode, settings.iconStyle)
            tvTitle.setTextColor(settings.fontColor)
            val subColor = Color.argb(
                175,
                Color.red(settings.fontColor),
                Color.green(settings.fontColor),
                Color.blue(settings.fontColor)
            )
            tvTime.text = lesson.timeRange()
            tvTime.setTextColor(subColor)
            itemView.setOnClickListener { onEdit(lesson) }
            btnDelete.setOnClickListener { onDelete(lesson) }
        }
    }
}
