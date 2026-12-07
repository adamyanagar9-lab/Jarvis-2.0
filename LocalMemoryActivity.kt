package com.blurr.voice

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.blurr.voice.data.Memory
import com.blurr.voice.data.MemoryManager
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Local, offline-capable manager for the Room memories used by the agent. */
class LocalMemoryActivity : AppCompatActivity() {
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private lateinit var count: TextView
    private val manager by lazy { MemoryManager.getInstance(this) }
    private var allMemories: List<Memory> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            setBackgroundColor(Color.rgb(8, 14, 27))
        }
        root.addView(TextView(this).apply {
            text = "JARVIS MEMORY VAULT"; textSize = 22f; setTextColor(Color.CYAN)
        })
        root.addView(TextView(this).apply {
            text = "These memories are stored locally on this phone and can help JARVIS personalize future tasks. Review or delete anything you don't want saved."
            textSize = 13f; setTextColor(Color.LTGRAY); setPadding(0, dp(8), 0, dp(12))
        })
        count = TextView(this).apply { textSize = 13f; setTextColor(Color.WHITE) }
        root.addView(count)
        val useMemorySwitch = Switch(this).apply {
            text = "Allow JARVIS to use relevant saved memories in AI requests"
            setTextColor(Color.WHITE)
            textSize = 13f
            isChecked = getSharedPreferences("jarvis_memory_privacy", MODE_PRIVATE)
                .getBoolean("allow_ai_memory_context", false)
            setOnCheckedChangeListener { _, checked ->
                getSharedPreferences("jarvis_memory_privacy", MODE_PRIVATE).edit()
                    .putBoolean("allow_ai_memory_context", checked).apply()
                Toast.makeText(this@LocalMemoryActivity,
                    if (checked) "Memory context enabled" else "Memory context disabled",
                    Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(useMemorySwitch)
        root.addView(TextView(this).apply {
            text = "Off by default. When enabled, up to 3 relevant saved memories may be included in a task sent to the configured AI provider. Memories remain stored locally; disabling this stops future memory context from being attached."
            textSize = 11f; setTextColor(Color.LTGRAY); setPadding(0, dp(4), 0, dp(10))
        })
        search = EditText(this).apply {
            hint = "Search saved memories"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            setSingleLine(true)
        }
        root.addView(search)
        root.addView(actionButton("+ ADD MEMORY") { showEditor(null) })
        root.addView(actionButton("CLEAR ALL MEMORIES") {
            AlertDialog.Builder(this).setTitle("Clear all local memories?")
                .setMessage("This permanently deletes the memories stored in JARVIS's local memory database.")
                .setNegativeButton("CANCEL", null).setPositiveButton("DELETE ALL") { _, _ ->
                    lifecycleScope.launch { manager.clearAllMemories(); refresh() }
                }.show()
        })
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { render() }
            override fun afterTextChanged(s: Editable?) {}
        })
        refresh()
    }

    private fun refresh() {
        lifecycleScope.launch {
            allMemories = manager.getAllMemoriesList()
            count.text = "${allMemories.size} saved ${if (allMemories.size == 1) "memory" else "memories"}"
            render()
        }
    }

    private fun render() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val query = search.text.toString().trim()
        val shown = allMemories.filter { it.originalText.contains(query, ignoreCase = true) }
        if (shown.isEmpty()) {
            list.addView(TextView(this).apply {
                text = if (allMemories.isEmpty()) "No local memories yet. Add one above." else "No memories match your search."
                setTextColor(Color.LTGRAY); textSize = 14f; setPadding(0, dp(20), 0, dp(20))
            })
        }
        shown.forEach { memory ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
                setBackgroundColor(Color.rgb(22, 32, 50))
            }
            card.addView(TextView(this).apply {
                text = memory.originalText; textSize = 15f; setTextColor(Color.WHITE)
            })
            card.addView(TextView(this).apply {
                text = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(memory.timestamp))
                textSize = 11f; setTextColor(Color.LTGRAY); setPadding(0, dp(6), 0, 0)
            })
            val buttons = LinearLayout(this).apply { gravity = Gravity.END }
            buttons.addView(actionButton("EDIT") { showEditor(memory) })
            buttons.addView(actionButton("DELETE") {
                AlertDialog.Builder(this@LocalMemoryActivity).setMessage("Delete this memory?")
                    .setNegativeButton("CANCEL", null).setPositiveButton("DELETE") { _, _ ->
                        lifecycleScope.launch { manager.deleteMemoryById(memory.id); refresh() }
                    }.show()
            })
            card.addView(buttons)
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
    }

    private fun showEditor(existing: Memory?) {
        val editor = EditText(this).apply {
            hint = "Example: I prefer short explanations with examples"
            setText(existing?.originalText ?: ""); minLines = 3; gravity = Gravity.TOP
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        AlertDialog.Builder(this).setTitle(if (existing == null) "Add a memory" else "Edit memory")
            .setView(editor).setNegativeButton("CANCEL", null)
            .setPositiveButton("SAVE") { _, _ ->
                val value = editor.text.toString().trim()
                if (value.isBlank()) {
                    Toast.makeText(this, "Memory cannot be empty.", Toast.LENGTH_SHORT).show()
                } else lifecycleScope.launch {
                    val ok = if (existing == null) manager.addMemory(value, checkDuplicates = false)
                    else manager.updateMemory(existing.id, value)
                    Toast.makeText(this@LocalMemoryActivity, if (ok) "Memory saved" else "Couldn't save memory", Toast.LENGTH_SHORT).show()
                    refresh()
                }
            }.show()
    }

    private fun actionButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = 12f; setTextColor(Color.CYAN); gravity = Gravity.CENTER
        setPadding(dp(12), dp(10), dp(12), dp(10)); isClickable = true; isFocusable = true
        setOnClickListener { action() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
