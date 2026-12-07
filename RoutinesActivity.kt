package com.blurr.voice

import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.blurr.voice.v2.AgentService
import org.json.JSONArray
import org.json.JSONObject

/** User-authored, locally stored routines. Execution is delegated to the existing agent/action approval pipeline. */
class RoutinesActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("jarvis_routines", MODE_PRIVATE) }
    private lateinit var list: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(20))
            setBackgroundColor(Color.rgb(8, 14, 27))
        }
        root.addView(TextView(this).apply {
            text = "AUTOMATION ROUTINES"
            textSize = 21f; setTextColor(Color.CYAN); gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        })
        root.addView(TextView(this).apply {
            text = "Create reusable step-by-step instructions. Routines stay on this phone. Run one here, or manage routines by voice/chat: 'List routines', 'Create routine Morning: open calendar; read today's tasks', or 'Delete routine Morning' (JARVIS asks first; say 'Confirm delete routine Morning' to confirm). To run one, say 'Run my morning routine'. Protected actions still use the existing approval checks."
            textSize = 14f; setTextColor(Color.LTGRAY); setPadding(0, 0, 0, dp(16))
        })
        root.addView(actionButton("+ CREATE ROUTINE") { showEditor(null, -1) })
        root.addView(actionButton("OPEN SCHEDULED AUTOMATIONS") {
            startActivity(android.content.Intent(this, com.blurr.voice.triggers.ui.TriggersActivity::class.java))
        })
        root.addView(TextView(this).apply {
            text = "YOUR ROUTINES"; textSize = 12f; setTextColor(Color.CYAN)
            setPadding(0, dp(22), 0, dp(10))
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        render()
    }

    private fun actionButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = 14f; gravity = Gravity.CENTER
        setTextColor(Color.WHITE); setPadding(dp(14), dp(14), dp(14), dp(14))
        setBackgroundColor(Color.rgb(23, 43, 67)); isClickable = true; isFocusable = true
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
    }

    private fun records(): JSONArray = try { JSONArray(prefs.getString("items", "[]")) } catch (_: Exception) { JSONArray() }

    private fun render() {
        list.removeAllViews()
        val data = records()
        if (data.length() == 0) {
            list.addView(TextView(this).apply { text = "No routines saved yet."; setTextColor(Color.LTGRAY); textSize = 14f })
            return
        }
        for (i in data.length() - 1 downTo 0) {
            val item = data.optJSONObject(i) ?: continue
            val title = item.optString("title", "Untitled routine")
            val steps = item.optString("steps", "")
            val card = TextView(this).apply {
                text = "$title\n${steps.lines().filter { it.isNotBlank() }.size} steps • Tap to open"
                textSize = 14f; setTextColor(Color.WHITE); setPadding(dp(15), dp(15), dp(15), dp(15))
                setBackgroundColor(Color.rgb(19, 29, 48)); isClickable = true; isFocusable = true
                setOnClickListener { showRoutine(title, steps, i) }
            }
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
        }
    }

    private fun showEditor(existing: JSONObject?, index: Int) {
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), 0) }
        val title = EditText(this).apply { hint = "Routine name"; setText(existing?.optString("title", "") ?: "") }
        val steps = EditText(this).apply {
            hint = "One step per line, in the order JARVIS should do them"
            minLines = 6; gravity = Gravity.TOP
            setText(existing?.optString("steps", "") ?: "")
        }
        form.addView(title); form.addView(steps)
        AlertDialog.Builder(this).setTitle(if (existing == null) "Create routine" else "Edit routine")
            .setView(form).setNegativeButton("CANCEL", null).setPositiveButton("SAVE") { _, _ ->
                val name = title.text.toString().trim()
                val body = steps.text.toString().trim()
                val lines = body.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotBlank() }
                if (name.isBlank() || lines.isEmpty() || lines.size > 12) {
                    Toast.makeText(this, "Add a name and 1–12 steps.", Toast.LENGTH_LONG).show()
                } else {
                    val all = records()
                    val item = JSONObject().put("title", name).put("steps", lines.joinToString("\n"))
                    if (index >= 0 && index < all.length()) all.put(index, item) else all.put(item)
                    prefs.edit().putString("items", all.toString()).apply()
                    render()
                }
            }.show()
    }

    private fun showRoutine(title: String, steps: String, index: Int) {
        AlertDialog.Builder(this).setTitle(title).setMessage(steps)
            .setPositiveButton("RUN") { _, _ ->
                AlertDialog.Builder(this).setTitle("Run $title?")
                    .setMessage("JARVIS will process these steps in order. It may ask for approval before protected actions. Review the steps before continuing.")
                    .setNegativeButton("CANCEL", null).setPositiveButton("CONTINUE") { _, _ ->
                        val task = "Run this user-created routine in order. Complete each step before moving to the next. If a step is unclear or cannot be completed, stop and explain rather than guessing. Ask for required approvals before protected actions. Routine: $title\nSteps:\n" + steps.lines().mapIndexed { i, line -> "${i + 1}. $line" }.joinToString("\n")
                        AgentService.start(this, task)
                        Toast.makeText(this, "Routine sent to JARVIS.", Toast.LENGTH_SHORT).show()
                    }.show()
            }
            .setNeutralButton("EDIT") { _, _ -> showEditor(JSONObject().put("title", title).put("steps", steps), index) }
            .setNegativeButton("DELETE") { _, _ ->
                val all = records(); if (index in 0 until all.length()) all.remove(index)
                prefs.edit().putString("items", all.toString()).apply(); render()
            }.show()
    }
}
