package com.studywidget.app.ui.dialogs

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.NumberPicker
import android.widget.TextView
import android.widget.Toast
import com.studywidget.app.R
import com.studywidget.app.data.AppearanceSettings
import com.studywidget.app.model.Lesson
import com.studywidget.app.ui.anim.MotionBlurUtils
import java.util.Locale
import java.util.UUID

object GlassDialogs {

    fun showLessonEditorDialog(
        context: Context,
        settings: AppearanceSettings,
        existing: Lesson?,
        defaultNumber: Int,
        onSave: (Lesson) -> Unit
    ) {
        val dialog = createGlassDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_edit_lesson, null)
        dialog.setContentView(view)

        val tvHeader = view.findViewById<TextView>(R.id.tvDialogTitle)
        val etNumber = view.findViewById<EditText>(R.id.etLessonNumber)
        val etSubject = view.findViewById<EditText>(R.id.etSubjectName)
        val btnStart = view.findViewById<Button>(R.id.btnStartTime)
        val btnEnd = view.findViewById<Button>(R.id.btnEndTime)
        val btnCancel = view.findViewById<Button>(R.id.btnDialogCancel)
        val btnSave = view.findViewById<Button>(R.id.btnDialogSave)

        tvHeader.text = if (existing == null) "Новый урок" else "Редактировать урок"

        var startTime = existing?.startTime ?: "09:00"
        var endTime = existing?.endTime ?: "09:45"

        etNumber.setText((existing?.number ?: defaultNumber).toString())
        etSubject.setText(existing?.subject ?: "")
        btnStart.text = "Начало\n$startTime"
        btnEnd.text = "Конец\n$endTime"

        btnStart.setOnClickListener {
            showCustomTimePicker(context, settings, "Начало урока", startTime) { picked ->
                startTime = picked
                btnStart.text = "Начало\n$startTime"
                // Автоматически сдвинуть конец на +45 мин, если он стал раньше начала
                val startMin = Lesson.parseMinutes(startTime)
                if (Lesson.parseMinutes(endTime) <= startMin) {
                    val autoEnd = (startMin + 45).coerceAtMost(23 * 60 + 59)
                    endTime = String.format(Locale.US, "%02d:%02d", autoEnd / 60, autoEnd % 60)
                    btnEnd.text = "Конец\n$endTime"
                }
            }
        }

        btnEnd.setOnClickListener {
            showCustomTimePicker(context, settings, "Конец урока", endTime) { picked ->
                endTime = picked
                btnEnd.text = "Конец\n$endTime"
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val number = etNumber.text.toString().toIntOrNull() ?: defaultNumber
            val subject = etSubject.text.toString().trim()
            if (subject.isEmpty()) {
                Toast.makeText(context, "Введите название предмета", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (Lesson.parseMinutes(endTime) <= Lesson.parseMinutes(startTime)) {
                Toast.makeText(context, "Время окончания должно быть позже начала", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val updated = Lesson(
                id = existing?.id ?: UUID.randomUUID().toString(),
                number = number,
                subject = subject,
                startTime = startTime,
                endTime = endTime
            )
            onSave(updated)
            dialog.dismiss()
        }

        dialog.show()
        applyGlassWidth(dialog)
        MotionBlurUtils.animateDialogPopIn(view, settings)
    }

    fun showCustomTimePicker(
        context: Context,
        settings: AppearanceSettings,
        title: String,
        initialTime: String,
        onTimePicked: (String) -> Unit
    ) {
        val dialog = createGlassDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_custom_time_picker, null)
        dialog.setContentView(view)

        val tvTitle = view.findViewById<TextView>(R.id.tvTimePickerTitle)
        val npHour = view.findViewById<NumberPicker>(R.id.npHour)
        val npMinute = view.findViewById<NumberPicker>(R.id.npMinute)
        val btnCancel = view.findViewById<Button>(R.id.btnTimeCancel)
        val btnOk = view.findViewById<Button>(R.id.btnTimeOk)

        tvTitle.text = title
        val mins = Lesson.parseMinutes(initialTime)

        npHour.minValue = 0
        npHour.maxValue = 23
        npHour.value = (mins / 60).coerceIn(0, 23)
        npHour.setFormatter { String.format(Locale.US, "%02d", it) }
        npHour.wrapSelectorWheel = true

        npMinute.minValue = 0
        npMinute.maxValue = 59
        npMinute.value = (mins % 60).coerceIn(0, 59)
        npMinute.setFormatter { String.format(Locale.US, "%02d", it) }
        npMinute.wrapSelectorWheel = true

        val presetIds = listOf(
            R.id.btnPreset0900 to (9 to 0),
            R.id.btnPreset1000 to (10 to 0),
            R.id.btnPreset1100 to (11 to 0),
            R.id.btnPreset1200 to (12 to 0),
            R.id.btnPreset1300 to (13 to 0),
            R.id.btnPreset1400 to (14 to 0)
        )
        for ((id, hm) in presetIds) {
            view.findViewById<Button>(id).setOnClickListener {
                npHour.value = hm.first
                npMinute.value = hm.second
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnOk.setOnClickListener {
            val formatted = String.format(Locale.US, "%02d:%02d", npHour.value, npMinute.value)
            onTimePicked(formatted)
            dialog.dismiss()
        }

        dialog.show()
        applyGlassWidth(dialog)
        MotionBlurUtils.animateDialogPopIn(view, settings)
    }

    fun showDeleteConfirmDialog(
        context: Context,
        settings: AppearanceSettings,
        lessonTitle: String,
        onConfirm: () -> Unit
    ) {
        val dialog = createGlassDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_confirm_delete, null)
        dialog.setContentView(view)

        view.findViewById<TextView>(R.id.tvDeleteSubtitle).text =
            "Удалить «$lessonTitle» из расписания?"

        view.findViewById<Button>(R.id.btnDeleteCancel).setOnClickListener { dialog.dismiss() }
        view.findViewById<Button>(R.id.btnDeleteConfirm).setOnClickListener {
            onConfirm()
            dialog.dismiss()
        }

        dialog.show()
        applyGlassWidth(dialog)
        MotionBlurUtils.animateDialogPopIn(view, settings)
    }

    private fun createGlassDialog(context: Context): Dialog {
        return Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setCancelable(true)
        }
    }

    private fun applyGlassWidth(dialog: Dialog) {
        val width = (dialog.context.resources.displayMetrics.widthPixels * 0.90f).toInt()
        dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
}
