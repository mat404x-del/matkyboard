package com.matkey.keyboard

import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import android.util.TypedValue

class MatKeyService : InputMethodService() {
    private var isPersian = true
    private var symbols = false
    private var caps = false
    private lateinit var keyboard: LinearLayout

    private val faRows = listOf(
        listOf("ض","ص","ث","ق","ف","غ","ع","ه","خ","ح","ج"),
        listOf("ش","س","ی","ب","ل","ا","ت","ن","م","ک","گ"),
        listOf("ظ","ط","ز","ر","ذ","د","پ","و","چ")
    )
    private val enRows = listOf(
        listOf("q","w","e","r","t","y","u","i","o","p"),
        listOf("a","s","d","f","g","h","j","k","l"),
        listOf("z","x","c","v","b","n","m")
    )
    private val symbolRows = listOf(
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("@","#","$","%","&","-","+","(",")","/"),
        listOf("*","\"","' ",":",";","!","?","=")
    )

    override fun onCreateInputView(): View {
        return buildKeyboard()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (::keyboard.isInitialized) refreshKeyboard()
    }

    private fun buildKeyboard(): View {
        keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(8), dp(6), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(20, 24, 38), Color.rgb(12, 15, 26))
            )
        }
        refreshKeyboard()
        return keyboard
    }

    private fun refreshKeyboard() {
        if (!::keyboard.isInitialized) return
        keyboard.removeAllViews()

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addKey(top, if (isPersian) "فا" else "EN", 1.0f, true) {
            isPersian = !isPersian
            symbols = false
            refreshKeyboard()
        }
        addKey(top, if (symbols) "ABC" else "?123", 1.25f, true) {
            symbols = !symbols
            refreshKeyboard()
        }
        addKey(top, "⌫", 1.0f, true) { deleteCharacter() }
        addKey(top, "✓", 0.9f, true) { currentInputConnection?.performEditorAction(EditorInfo.IME_ACTION_DONE) }
        keyboard.addView(top, rowParams())

        val rows = when {
            symbols -> symbolRows
            isPersian -> faRows
            else -> enRows
        }
        rows.forEachIndexed { index, row ->
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            if (index == 2 && !symbols) {
                addKey(line, "⇧", 1.15f, true) { caps = !caps; refreshKeyboard() }
            }
            row.forEach { key ->
                val label = if (!isPersian && !symbols && caps) key.uppercase() else key.trim()
                addKey(line, label, 1.0f, false) { commit(label) }
            }
            if (index == 2 && !symbols) {
                addKey(line, "⌫", 1.15f, true) { deleteCharacter() }
            }
            keyboard.addView(line, rowParams())
        }

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        addKey(bottom, "🌐", 0.9f, true) {
            try { switchToNextInputMethod(false) } catch (_: Exception) {
                isPersian = !isPersian
                refreshKeyboard()
            }
        }
        addKey(bottom, ",", 0.75f, true) { commit(",") }
        addKey(bottom, "فاصله", 4.0f, true) { commit(" ") }
        addKey(bottom, ".", 0.75f, true) { commit(".") }
        addKey(bottom, "↵", 1.0f, true) { handleEnter() }
        keyboard.addView(bottom, rowParams())
    }

    private fun addKey(parent: LinearLayout, label: String, weight: Float, special: Boolean, action: () -> Unit) {
        val key = TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(if (special) Color.WHITE else Color.rgb(239, 242, 255))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label.length > 3) 13f else 19f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = dp(11).toFloat()
                setColor(if (special) Color.rgb(58, 69, 100) else Color.rgb(39, 46, 67))
                setStroke(dp(1), Color.argb(45, 255, 255, 255))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            elevation = dp(2).toFloat()
        }
        val lp = LinearLayout.LayoutParams(0, dp(49), weight).apply {
            setMargins(dp(2), dp(4), dp(2), dp(4))
        }
        parent.addView(key, lp)
    }

    private fun rowParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun commit(value: String) {
        currentInputConnection?.commitText(value, 1)
    }

    private fun deleteCharacter() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    private fun handleEnter() {
        val info = currentInputEditorInfo
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            currentInputConnection?.performEditorAction(action)
        } else {
            commit("\n")
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
