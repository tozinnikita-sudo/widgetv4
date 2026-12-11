package com.studywidget.app.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.google.android.material.tabs.TabLayout
import com.studywidget.app.R
import com.studywidget.app.data.AnimationPreset
import com.studywidget.app.data.AppearanceRepository
import com.studywidget.app.data.AppearanceSettings
import com.studywidget.app.data.BackgroundStyle
import com.studywidget.app.data.IconStyle
import com.studywidget.app.data.NumberingMode
import com.studywidget.app.data.PetType
import com.studywidget.app.ui.anim.MotionBlurUtils
import com.studywidget.app.ui.views.RgbColorPickerView
import com.studywidget.app.widget.StudyWidgetProvider
import java.util.Locale

class AppearanceFragment : Fragment() {

    private lateinit var repo: AppearanceRepository
    private lateinit var settings: AppearanceSettings

    private lateinit var tabSub: TabLayout
    private lateinit var panelColor: View
    private lateinit var panelStyle: View
    private lateinit var panelIcons: View
    private lateinit var panelPets: View
    private lateinit var panelAnimations: View

    private var activeSubTab = 0
    private var colorTarget = 0 // 0=font, 1=bg, 2=tabs

    // Color panel views
    private lateinit var colorPicker: RgbColorPickerView
    private lateinit var etHexCode: EditText
    private lateinit var viewColorPreview: View
    private lateinit var btnTargetFont: Button
    private lateinit var btnTargetBg: Button
    private lateinit var btnTargetTabs: Button

    // Style panel views
    private lateinit var containerBgStyles: LinearLayout
    private lateinit var btnNumNumbers: Button
    private lateinit var btnNumDots: Button
    private lateinit var seekOpacity: SeekBar
    private lateinit var tvOpacityVal: TextView

    // Icons panel views
    private lateinit var containerIconStyles: LinearLayout

    // Pets panel views
    private lateinit var cardPetClawd: View
    private lateinit var cardPetZombie: View
    private lateinit var cardPetSkeleton: View
    private lateinit var cardPetNone: View

    // Animations panel views
    private lateinit var swMaster: SwitchCompat
    private lateinit var swTabs: SwitchCompat
    private lateinit var swLessons: SwitchCompat
    private lateinit var swScroll: SwitchCompat
    private lateinit var swUi: SwitchCompat
    private lateinit var swWidget: SwitchCompat
    private lateinit var containerAnimPresets: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_appearance, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repo = AppearanceRepository(requireContext())
        settings = repo.load()

        tabSub = view.findViewById(R.id.tabAppearanceSub)
        tabSub.clipToOutline = true

        panelColor = view.findViewById(R.id.panelColor)
        panelStyle = view.findViewById(R.id.panelStyle)
        panelIcons = view.findViewById(R.id.panelIcons)
        panelPets = view.findViewById(R.id.panelPets)
        panelAnimations = view.findViewById(R.id.panelAnimations)

        listOf("Цвет", "Вид", "Значки", "Питомцы", "Анимации").forEach { title ->
            tabSub.addTab(tabSub.newTab().setText(title))
        }
        tabSub.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val fromRight = tab.position >= activeSubTab
                activeSubTab = tab.position
                showSubPanel(tab.position, fromRight)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        setupColorPanel(view)
        setupStylePanel(view)
        setupIconsPanel(view)
        setupPetsPanel(view)
        setupAnimationsPanel(view)

        showSubPanel(0, fromRight = true, animate = false)
    }

    private fun showSubPanel(index: Int, fromRight: Boolean, animate: Boolean = true) {
        val panels = listOf(panelColor, panelStyle, panelIcons, panelPets, panelAnimations)
        panels.forEachIndexed { i, p ->
            p.visibility = if (i == index) View.VISIBLE else View.GONE
        }
        if (animate) {
            MotionBlurUtils.animateViewReveal(panels[index], settings, fromRight)
        }
    }

    private fun persistAndNotify() {
        repo.save(settings)
        StudyWidgetProvider.updateAllWidgets(requireContext())
        (activity as? MainActivity)?.onAppearanceUpdated(settings)
    }

    // -------------------- 1. ЦВЕТ --------------------
    private fun setupColorPanel(root: View) {
        colorPicker = root.findViewById(R.id.rgbColorPicker)
        etHexCode = root.findViewById(R.id.etHexColor)
        viewColorPreview = root.findViewById(R.id.viewColorPreview)
        btnTargetFont = root.findViewById(R.id.btnTargetFont)
        btnTargetBg = root.findViewById(R.id.btnTargetBg)
        btnTargetTabs = root.findViewById(R.id.btnTargetTabs)

        val btnCopyHex = root.findViewById<Button>(R.id.btnCopyHex)
        val btnApplyHex = root.findViewById<Button>(R.id.btnApplyHex)

        btnTargetFont.setOnClickListener { selectColorTarget(0) }
        btnTargetBg.setOnClickListener { selectColorTarget(1) }
        btnTargetTabs.setOnClickListener { selectColorTarget(2) }

        colorPicker.onColorChanged = { picked ->
            applyColorToTarget(picked)
            updateColorPreview(picked)
        }

        btnCopyHex.setOnClickListener {
            val hex = etHexCode.text.toString().trim()
            val cm = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("HEX Color", hex))
            Toast.makeText(requireContext(), "Скопировано: $hex", Toast.LENGTH_SHORT).show()
        }

        btnApplyHex.setOnClickListener {
            val raw = etHexCode.text.toString().trim()
            val normalized = if (raw.startsWith("#")) raw else "#$raw"
            try {
                val parsed = Color.parseColor(normalized)
                colorPicker.setColor(parsed)
                applyColorToTarget(parsed)
                updateColorPreview(parsed)
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "Неверный HEX (пример: #FFFFA201)", Toast.LENGTH_SHORT).show()
            }
        }

        selectColorTarget(0)
    }

    private fun selectColorTarget(target: Int) {
        colorTarget = target
        val activeColor = settings.tabColor
        val idleColor = Color.parseColor("#24FFFFFF")

        listOf(btnTargetFont, btnTargetBg, btnTargetTabs).forEachIndexed { idx, btn ->
            btn.backgroundTintList = android.content.res.ColorStateList.valueOf(
                if (idx == target) activeColor else idleColor
            )
        }
        val current = when (target) {
            0 -> settings.fontColor
            1 -> settings.bgColor
            else -> settings.tabColor
        }
        colorPicker.setColor(current)
        updateColorPreview(current)
    }

    private fun applyColorToTarget(color: Int) {
        settings = when (colorTarget) {
            0 -> settings.copy(fontColor = color)
            1 -> settings.copy(bgColor = color)
            else -> settings.copy(tabColor = color)
        }
        persistAndNotify()
    }

    private fun updateColorPreview(color: Int) {
        val hex = String.format(Locale.US, "#%08X", color)
        etHexCode.setText(hex)
        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 24f
            setColor(color)
            setStroke(2, Color.parseColor("#55FFFFFF"))
        }
        viewColorPreview.background = drawable
    }

    // -------------------- 2. ВИД --------------------
    private fun setupStylePanel(root: View) {
        btnNumNumbers = root.findViewById(R.id.btnNumNumbers)
        btnNumDots = root.findViewById(R.id.btnNumDots)
        containerBgStyles = root.findViewById(R.id.containerBgStyles)
        seekOpacity = root.findViewById(R.id.seekBgOpacity)
        tvOpacityVal = root.findViewById(R.id.tvOpacityValue)

        btnNumNumbers.setOnClickListener {
            settings = settings.copy(numberingMode = NumberingMode.NUMBERS)
            refreshStylePanel()
            persistAndNotify()
        }
        btnNumDots.setOnClickListener {
            settings = settings.copy(numberingMode = NumberingMode.DOTS)
            refreshStylePanel()
            persistAndNotify()
        }

        seekOpacity.max = 100
        seekOpacity.progress = settings.bgOpacity
        tvOpacityVal.text = "${settings.bgOpacity}%"
        seekOpacity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvOpacityVal.text = "$progress%"
                if (fromUser) {
                    settings = settings.copy(bgOpacity = progress)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                persistAndNotify()
            }
        })

        refreshStylePanel()
    }

    private fun refreshStylePanel() {
        val accent = settings.tabColor
        val idle = Color.parseColor("#24FFFFFF")
        btnNumNumbers.backgroundTintList = android.content.res.ColorStateList.valueOf(
            if (settings.numberingMode == NumberingMode.NUMBERS) accent else idle
        )
        btnNumDots.backgroundTintList = android.content.res.ColorStateList.valueOf(
            if (settings.numberingMode == NumberingMode.DOTS) accent else idle
        )

        containerBgStyles.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())
        BackgroundStyle.entries.forEach { style ->
            val card = inflater.inflate(R.layout.item_option_card, containerBgStyles, false)
            card.findViewById<TextView>(R.id.tvOptionTitle).text = style.label
            card.findViewById<TextView>(R.id.tvOptionSubtitle).text = style.subtitle
            val selected = settings.backgroundStyle == style
            card.setBackgroundResource(
                if (selected) R.drawable.bg_option_selected else R.drawable.bg_liquid_glass_card
            )
            card.setOnClickListener {
                settings = settings.copy(backgroundStyle = style)
                refreshStylePanel()
                persistAndNotify()
            }
            containerBgStyles.addView(card)
        }
    }

    // -------------------- 3. ЗНАЧКИ --------------------
    private fun setupIconsPanel(root: View) {
        containerIconStyles = root.findViewById(R.id.containerIconStyles)
        refreshIconsPanel()
    }

    private fun refreshIconsPanel() {
        containerIconStyles.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())
        IconStyle.entries.forEach { style ->
            val card = inflater.inflate(R.layout.item_option_card, containerIconStyles, false)
            card.findViewById<TextView>(R.id.tvOptionTitle).text = style.label
            card.findViewById<TextView>(R.id.tvOptionSubtitle).text = style.subtitle
            val selected = settings.iconStyle == style
            card.setBackgroundResource(
                if (selected) R.drawable.bg_option_selected else R.drawable.bg_liquid_glass_card
            )
            card.setOnClickListener {
                settings = settings.copy(iconStyle = style)
                refreshIconsPanel()
                persistAndNotify()
            }
            containerIconStyles.addView(card)
        }
    }

    // -------------------- 4. ПИТОМЦЫ --------------------
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupPetsPanel(root: View) {
        cardPetClawd = root.findViewById(R.id.cardPetClawd)
        cardPetZombie = root.findViewById(R.id.cardPetZombie)
        cardPetSkeleton = root.findViewById(R.id.cardPetSkeleton)
        cardPetNone = root.findViewById(R.id.cardPetNone)

        setupPetWebView(root.findViewById(R.id.wvPetClawd), "file:///android_asset/pets/clawd.html")
        setupPetWebView(root.findViewById(R.id.wvPetZombie), "file:///android_asset/pets/zombie.html")
        setupPetWebView(root.findViewById(R.id.wvPetSkeleton), "file:///android_asset/pets/skeleton.html")

        cardPetClawd.setOnClickListener { selectPet(PetType.CLAWD) }
        cardPetZombie.setOnClickListener { selectPet(PetType.ZOMBIE) }
        cardPetSkeleton.setOnClickListener { selectPet(PetType.SKELETON) }
        cardPetNone.setOnClickListener { selectPet(PetType.NONE) }

        refreshPetSelection()
    }

    private fun setupPetWebView(wv: WebView, url: String) {
        wv.setBackgroundColor(Color.TRANSPARENT)
        wv.settings.loadWithOverviewMode = true
        wv.settings.useWideViewPort = true
        wv.isVerticalScrollBarEnabled = false
        wv.isHorizontalScrollBarEnabled = false
        wv.setOnTouchListener { _, _ -> true } // Пропускаем клик на родительскую карточку
        wv.loadUrl(url)
    }

    private fun selectPet(pet: PetType) {
        settings = settings.copy(selectedPet = pet)
        refreshPetSelection()
        persistAndNotify()
    }

    private fun refreshPetSelection() {
        val map = listOf(
            cardPetClawd to PetType.CLAWD,
            cardPetZombie to PetType.ZOMBIE,
            cardPetSkeleton to PetType.SKELETON,
            cardPetNone to PetType.NONE
        )
        map.forEach { (card, pet) ->
            card.setBackgroundResource(
                if (settings.selectedPet == pet) R.drawable.bg_option_selected else R.drawable.bg_liquid_glass_card
            )
        }
    }

    // -------------------- 5. АНИМАЦИИ --------------------
    private fun setupAnimationsPanel(root: View) {
        swMaster = root.findViewById(R.id.swAnimMaster)
        swTabs = root.findViewById(R.id.swAnimTabs)
        swLessons = root.findViewById(R.id.swAnimLessons)
        swScroll = root.findViewById(R.id.swAnimScroll)
        swUi = root.findViewById(R.id.swAnimUi)
        swWidget = root.findViewById(R.id.swAnimWidget)
        containerAnimPresets = root.findViewById(R.id.containerAnimPresets)

        swMaster.isChecked = settings.animationsMasterEnabled
        swTabs.isChecked = settings.animTabTransitions
        swLessons.isChecked = settings.animLessonAddRemove
        swScroll.isChecked = settings.animScheduleScroll
        swUi.isChecked = settings.animUiElements
        swWidget.isChecked = settings.animWidgetMotion

        updateSubSwitchesEnabled()

        swMaster.setOnCheckedChangeListener { _, checked ->
            settings = settings.copy(animationsMasterEnabled = checked)
            updateSubSwitchesEnabled()
            persistAndNotify()
        }
        swTabs.setOnCheckedChangeListener { _, checked ->
            settings = settings.copy(animTabTransitions = checked)
            persistAndNotify()
        }
        swLessons.setOnCheckedChangeListener { _, checked ->
            settings = settings.copy(animLessonAddRemove = checked)
            persistAndNotify()
        }
        swScroll.setOnCheckedChangeListener { _, checked ->
            settings = settings.copy(animScheduleScroll = checked)
            persistAndNotify()
        }
        swUi.setOnCheckedChangeListener { _, checked ->
            settings = settings.copy(animUiElements = checked)
            persistAndNotify()
        }
        swWidget.setOnCheckedChangeListener { _, checked ->
            settings = settings.copy(animWidgetMotion = checked)
            persistAndNotify()
        }

        refreshAnimPresets()
    }

    private fun updateSubSwitchesEnabled() {
        val en = settings.animationsMasterEnabled
        listOf(swTabs, swLessons, swScroll, swUi, swWidget).forEach {
            it.isEnabled = en
            it.alpha = if (en) 1f else 0.45f
        }
    }

    private fun refreshAnimPresets() {
        containerAnimPresets.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())
        AnimationPreset.entries.forEach { preset ->
            val card = inflater.inflate(R.layout.item_option_card, containerAnimPresets, false)
            card.findViewById<TextView>(R.id.tvOptionTitle).text = preset.label
            card.findViewById<TextView>(R.id.tvOptionSubtitle).text =
                "Motion Blur: ${preset.blurStrength.toInt()}px • ${preset.durationMs} мс"
            card.setBackgroundResource(
                if (settings.animationPreset == preset) R.drawable.bg_option_selected else R.drawable.bg_liquid_glass_card
            )
            card.setOnClickListener {
                settings = settings.copy(animationPreset = preset)
                refreshAnimPresets()
                persistAndNotify()
            }
            containerAnimPresets.addView(card)
        }
    }
}
