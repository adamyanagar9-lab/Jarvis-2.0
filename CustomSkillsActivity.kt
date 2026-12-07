package com.blurr.voice

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.blurr.voice.v2.AgentService
import org.json.JSONArray
import org.json.JSONObject

/** Locally stored reusable instruction skills. Skills cannot install code or grant permissions. */
class CustomSkillsActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("jarvis_custom_skills", MODE_PRIVATE) }
    private lateinit var list: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val cyan = Color.rgb(80, 220, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Custom Skills"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(20))
            setBackgroundColor(Color.rgb(7, 13, 25))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        root.addView(label("SELF-IMPROVEMENT & SKILLS", 21, cyan, true))
        root.addView(label("Create reusable instructions that teach JARVIS how you want a task handled. Skills are saved on this phone and run through the existing agent and permission checks. They do not install executable code or bypass Android permissions.", 13, Color.LTGRAY, false).apply { setPadding(0, dp(8), 0, dp(16)) })
        root.addView(button("+ CREATE CUSTOM SKILL") { editor(null, -1) })
        root.addView(button("RESTORE EXAMPLE SKILLS") { restoreExamples() })
        root.addView(Switch(this).apply {
            text = "AUTO-APPLY ONE RELEVANT SKILL"
            setTextColor(Color.WHITE)
            textSize = 14f
            isChecked = prefs.getBoolean("auto_apply_relevant_skills", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("auto_apply_relevant_skills", checked).apply()
                toast(if (checked) "Relevant skill matching enabled." else "Automatic skill matching disabled.")
            }
        }.apply { setPadding(0, dp(10), 0, dp(10)) })
        root.addView(label("Off by default. When enabled, JARVIS may attach one saved skill when its name and purpose clearly match your task. Skill instructions cannot override safety, permissions or your current request.", 12, Color.LTGRAY, false).apply { setPadding(0, 0, 0, dp(12)) })
        root.addView(label("YOUR SKILLS", 12, cyan, true).apply { setPadding(0, dp(18), 0, dp(8)) })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        render()
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun button(value: String, action: () -> Unit) = TextView(this).apply {
        text = value; textSize = 14f; gravity = Gravity.CENTER
        setTextColor(Color.WHITE); setPadding(dp(14), dp(14), dp(14), dp(14))
        setBackgroundColor(Color.rgb(23, 43, 67)); isClickable = true; isFocusable = true
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
    }

    private fun skills(): JSONArray = try { JSONArray(prefs.getString("skills", "[]")) } catch (_: Exception) { JSONArray() }

    private fun render() {
        list.removeAllViews()
        val data = skills()
        if (data.length() == 0) {
            list.addView(label("No custom skills yet. Create one or restore the examples.", 13, Color.LTGRAY, false))
            return
        }
        for (i in data.length() - 1 downTo 0) {
            val item = data.optJSONObject(i) ?: continue
            val name = item.optString("name", "Untitled skill")
            val purpose = item.optString("purpose", "")
            val card = TextView(this).apply {
                text = "$name\n$purpose\nTap to run, edit or delete"
                textSize = 14f; setTextColor(Color.WHITE); setPadding(dp(14), dp(14), dp(14), dp(14))
                setBackgroundColor(Color.rgb(19, 29, 48)); isClickable = true; isFocusable = true
                setOnClickListener { showSkill(item, i) }
            }
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
    }

    private fun editor(existing: JSONObject?, index: Int) {
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), 0) }
        val name = EditText(this).apply { hint = "Skill name"; setText(existing?.optString("name", "") ?: "") }
        val purpose = EditText(this).apply { hint = "When should JARVIS use this skill?"; setText(existing?.optString("purpose", "") ?: "") }
        val instructions = EditText(this).apply {
            hint = "Instructions for JARVIS (what to do, format, checks, limits...)"
            minLines = 7; gravity = Gravity.TOP
            setText(existing?.optString("instructions", "") ?: "")
        }
        form.addView(name); form.addView(purpose); form.addView(instructions)
        AlertDialog.Builder(this).setTitle(if (existing == null) "Create custom skill" else "Edit custom skill")
            .setView(form).setNegativeButton("CANCEL", null).setPositiveButton("SAVE") { _, _ ->
                val n = name.text.toString().trim()
                val p = purpose.text.toString().trim()
                val body = instructions.text.toString().trim()
                if (n.isBlank() || p.isBlank() || body.length < 10 || body.length > 5000) {
                    toast("Add a name, purpose and 10–5000 characters of instructions.")
                } else {
                    val all = skills()
                    val item = JSONObject().put("name", n).put("purpose", p).put("instructions", body)
                    if (index in 0 until all.length()) all.put(index, item) else {
                        if (all.length() >= 40) { toast("Skill limit reached (40). Delete one first."); return@setPositiveButton }
                        all.put(item)
                    }
                    prefs.edit().putString("skills", all.toString()).apply()
                    render(); toast("Skill saved on this phone.")
                }
            }.show()
    }

    private fun showSkill(item: JSONObject, index: Int) {
        val name = item.optString("name", "Custom skill")
        val purpose = item.optString("purpose", "")
        val instructions = item.optString("instructions", "")
        AlertDialog.Builder(this).setTitle(name).setMessage("$purpose\n\n$instructions")
            .setPositiveButton("RUN") { _, _ ->
                AlertDialog.Builder(this).setTitle("Run $name?")
                    .setMessage("JARVIS will follow these saved instructions. Phone actions remain subject to Android permissions and action confirmations.")
                    .setNegativeButton("CANCEL", null).setPositiveButton("CONTINUE") { _, _ ->
                        val task = "Apply this user-created skill to the task described below. Follow the skill instructions, stay within the user's request, and stop to explain if an instruction is unsafe, impossible, or unclear. Do not claim an action succeeded unless verified.\nSKILL: $name\nPURPOSE: $purpose\nINSTRUCTIONS:\n$instructions\n\nUSER TASK: Apply this skill now to its stated purpose. If the purpose does not specify a concrete task, ask the user what task they want done."
                        AgentService.start(this, task)
                        toast("Skill sent to JARVIS.")
                    }.show()
            }
            .setNeutralButton("EDIT") { _, _ -> editor(item, index) }
            .setNegativeButton("DELETE") { _, _ ->
                val all = skills(); if (index in 0 until all.length()) all.remove(index)
                prefs.edit().putString("skills", all.toString()).apply(); render()
            }.show()
    }

    private fun restoreExamples() {
        val all = skills()
        val examples = listOf(
            JSONObject().put("name", "Study Explainer").put("purpose", "Explain a school topic clearly at the learner's level").put("instructions", "Explain the topic in simple steps. Define key terms, give one everyday example, identify common misconceptions, and finish with three short check questions. Do not invent facts; say when uncertain."),
            JSONObject().put("name", "Research Checker").put("purpose", "Organise research and distinguish facts from assumptions").put("instructions", "Break the request into questions. Prefer reliable and recent sources when research tools are available. Separate verified facts, reasonable interpretations and unknowns. Include concise source references where available and never fabricate citations."),
            JSONObject().put("name", "Concise Planner").put("purpose", "Turn a goal into a practical checklist").put("instructions", "Clarify the desired outcome from the user's request. Produce an ordered checklist with realistic steps, dependencies and a way to verify completion. Keep the plan concise and do not perform external or sensitive actions without approval.")
        )
        for (example in examples) {
            val exists = (0 until all.length()).any { all.optJSONObject(it)?.optString("name") == example.optString("name") }
            if (!exists && all.length() < 40) all.put(example)
        }
        prefs.edit().putString("skills", all.toString()).apply(); render()
        toast("Example skills added where missing.")
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
