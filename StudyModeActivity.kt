package com.blurr.voice

import android.app.AlertDialog
import android.graphics.Color
import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Lightweight offline-first study workspace. */
class StudyModeActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("jarvis_study_mode", MODE_PRIVATE) }
    private lateinit var timerLabel: TextView
    private lateinit var timerButton: Button
    private lateinit var savedContainer: LinearLayout
    private lateinit var revisionContainer: LinearLayout
    private lateinit var appBlockContainer: LinearLayout
    private lateinit var appBlockStatus: TextView
    private var timer: CountDownTimer? = null
    private var remainingMs = 25L * 60L * 1000L
    private var running = false

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); buildScreen(); renderTimer(); renderSavedFlowcharts(); renderRevisionNotes(); renderAppBlockControls() }

    private fun buildScreen() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(20)); setBackgroundColor(Color.rgb(8, 13, 27)) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        content.addView(text("STUDY MODE", 25, Color.WHITE, true))
        content.addView(text("Focus • Learn • Organise", 14, Color.LTGRAY, false).apply { setPadding(0, dp(4), 0, dp(22)) })
        content.addView(section("FOCUS SESSION"))
        timerLabel = text("25:00", 42, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(12)) }
        content.addView(timerLabel)
        timerButton = button("START FOCUS") { toggleTimer() }; content.addView(timerButton)
        content.addView(button("RESET TIMER") { resetTimer() })
        content.addView(section("REVISION NOTES & QUIZZES"))
        content.addView(text("Save your own class notes on this device and generate simple practice questions from the material you provide.", 13, Color.LTGRAY, false))
        content.addView(button("+ CREATE REVISION NOTES") { showCreateRevisionNoteDialog() })
        content.addView(button("PRACTICE FROM SAVED NOTES") { showRevisionQuizPicker() })
        content.addView(text("SAVED REVISION NOTES", 12, Color.CYAN, true).apply { setPadding(0, dp(18), 0, dp(8)) })
        revisionContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(revisionContainer)
        content.addView(section("STUDY FLOWCHARTS"))
        content.addView(text("Create step-by-step flowcharts and keep them saved on this device.", 13, Color.LTGRAY, false))
        content.addView(button("+ CREATE FLOWCHART") { showCreateFlowchartDialog() })
        content.addView(text("SAVED FLOWCHARTS", 12, Color.CYAN, true).apply { setPadding(0, dp(22), 0, dp(8)) })
        savedContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(savedContainer)
        content.addView(section("STUDY ASSISTANT"))
        content.addView(text("Ask JARVIS in the main assistant chat to explain topics, create revision notes, or help solve questions. The timer and saved flowcharts work offline.", 13, Color.LTGRAY, false))
        content.addView(section("APP FOCUS CONTROLS"))
        content.addView(text("Choose installed apps to pause during a focus session. Blocking works only while JARVIS Accessibility access is enabled and app blocking is switched on.", 12, Color.LTGRAY, false))
        appBlockStatus = text("App blocking is OFF", 13, Color.CYAN, true).apply { setPadding(0, dp(12), 0, dp(4)) }
        content.addView(appBlockStatus)
        appBlockContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(appBlockContainer)
        content.addView(button("OPEN ACCESSIBILITY SETTINGS") { openAccessibilitySettings() })
        content.addView(button("START APP BLOCKING") { enableAppBlocking() })
        content.addView(button("STOP APP BLOCKING") { disableAppBlocking() })
        root.addView(button("CLOSE STUDY MODE") { finish() })
        setContentView(root)
    }


    private data class SocialApp(val label: String, val packageName: String)
    private val socialApps = listOf(
        SocialApp("Instagram", "com.instagram.android"),
        SocialApp("YouTube", "com.google.android.youtube"),
        SocialApp("Facebook", "com.facebook.katana"),
        SocialApp("Snapchat", "com.snapchat.android"),
        SocialApp("X", "com.twitter.android"),
        SocialApp("Reddit", "com.reddit.frontpage"),
        SocialApp("Discord", "com.discord")
    )

    private fun renderAppBlockControls() {
        appBlockContainer.removeAllViews()
        val selected = prefs.getStringSet("blocked_packages", emptySet())?.toMutableSet() ?: mutableSetOf()
        var found = 0
        socialApps.forEach { app ->
            val installed = try { packageManager.getApplicationInfo(app.packageName, 0); true } catch (_: Exception) { false }
            if (installed) {
                found++
                val check = CheckBox(this).apply {
                    text = app.label
                    textSize = 14f
                    setTextColor(Color.WHITE)
                    isChecked = selected.contains(app.packageName)
                    buttonTintList = android.content.res.ColorStateList.valueOf(Color.CYAN)
                    setOnCheckedChangeListener { _, checked ->
                        val updated = prefs.getStringSet("blocked_packages", emptySet())?.toMutableSet() ?: mutableSetOf()
                        if (checked) updated.add(app.packageName) else updated.remove(app.packageName)
                        prefs.edit().putStringSet("blocked_packages", updated).apply()
                    }
                }
                appBlockContainer.addView(check)
            }
        }
        if (found == 0) appBlockContainer.addView(text("No supported social apps were found. You can still use the focus timer and flowcharts.", 12, Color.LTGRAY, false))
        updateAppBlockStatus()
    }

    private fun updateAppBlockStatus() {
        val enabled = prefs.getBoolean("app_blocking_enabled", false)
        val count = prefs.getStringSet("blocked_packages", emptySet())?.size ?: 0
        appBlockStatus.text = if (enabled) "App blocking is ON • $count selected" else "App blocking is OFF • $count selected"
        appBlockStatus.setTextColor(if (enabled) Color.GREEN else Color.CYAN)
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val expected = ComponentName(this, ScreenInteractionService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun enableAppBlocking() {
        val selected = prefs.getStringSet("blocked_packages", emptySet()) ?: emptySet()
        if (selected.isEmpty()) {
            Toast.makeText(this, "Select at least one installed app first.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!isAccessibilityServiceEnabled()) {
            AlertDialog.Builder(this).setTitle("Accessibility access needed")
                .setMessage("To detect when a selected app opens, Android requires you to enable JARVIS Accessibility manually. JARVIS will only use it for the app-blocking feature after you switch blocking on here.")
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("OPEN SETTINGS") { _, _ -> openAccessibilitySettings() }.show()
            return
        }
        prefs.edit().putBoolean("app_blocking_enabled", true).apply()
        updateAppBlockStatus()
        Toast.makeText(this, "App blocking enabled for selected apps.", Toast.LENGTH_SHORT).show()
    }

    private fun disableAppBlocking() {
        prefs.edit().putBoolean("app_blocking_enabled", false).apply()
        updateAppBlockStatus()
        Toast.makeText(this, "App blocking stopped.", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        if (::appBlockStatus.isInitialized) renderAppBlockControls()
    }

    private fun section(label: String) = text(label, 12, Color.CYAN, true).apply { setPadding(0, dp(26), 0, dp(8)) }
    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply { text = value; textSize = size.toFloat(); setTextColor(color); if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD) }
    private fun button(label: String, action: () -> Unit) = Button(this).apply { text = label; isAllCaps = false; setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(22, 83, 112)); setOnClickListener { action() }; layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) } }

    private fun toggleTimer() {
        if (running) { timer?.cancel(); timer = null; running = false; timerButton.text = "RESUME FOCUS"; return }
        running = true; timerButton.text = "PAUSE FOCUS"
        timer = object : CountDownTimer(remainingMs, 1000) {
            override fun onTick(millisUntilFinished: Long) { remainingMs = millisUntilFinished; renderTimer() }
            override fun onFinish() { remainingMs = 0; running = false; renderTimer(); timerButton.text = "START FOCUS"; Toast.makeText(this@StudyModeActivity, "Focus session complete. Take a short break!", Toast.LENGTH_LONG).show() }
        }.start()
    }
    private fun resetTimer() { timer?.cancel(); timer = null; running = false; remainingMs = 25L * 60L * 1000L; timerButton.text = "START FOCUS"; renderTimer() }
    private fun renderTimer() { timerLabel.text = String.format(Locale.getDefault(), "%02d:%02d", remainingMs / 60000, (remainingMs % 60000) / 1000) }

    private fun showCreateFlowchartDialog() {
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val title = EditText(this).apply { hint = "Flowchart title" }
        val steps = EditText(this).apply { hint = "One step per line"; minLines = 4; gravity = Gravity.TOP }
        form.addView(title); form.addView(steps)
        AlertDialog.Builder(this).setTitle("New flowchart").setView(form).setNegativeButton("CANCEL", null).setPositiveButton("SAVE") { _, _ ->
            val name = title.text.toString().trim(); val lines = steps.text.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (name.isBlank() || lines.isEmpty()) Toast.makeText(this, "Add a title and at least one step.", Toast.LENGTH_SHORT).show()
            else { val all = loadFlowcharts(); all.put(JSONObject().put("title", name).put("steps", JSONArray(lines))); prefs.edit().putString("flowcharts", all.toString()).apply(); renderSavedFlowcharts() }
        }.show()
    }
    private fun loadFlowcharts(): JSONArray = try { JSONArray(prefs.getString("flowcharts", "[]")) } catch (_: Exception) { JSONArray() }

    private fun loadRevisionNotes(): JSONArray = try { JSONArray(prefs.getString("revision_notes", "[]")) } catch (_: Exception) { JSONArray() }

    private fun showCreateRevisionNoteDialog() {
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val topic = EditText(this).apply { hint = "Topic (e.g. Photosynthesis)" }
        val notes = EditText(this).apply { hint = "Paste or type your class notes here"; minLines = 6; gravity = Gravity.TOP }
        form.addView(topic); form.addView(notes)
        AlertDialog.Builder(this).setTitle("Create revision notes").setView(form)
            .setNegativeButton("CANCEL", null).setPositiveButton("SAVE") { _, _ ->
                val name = topic.text.toString().trim()
                val body = notes.text.toString().trim()
                if (name.isBlank() || body.isBlank()) {
                    Toast.makeText(this, "Add a topic and some notes first.", Toast.LENGTH_SHORT).show()
                } else {
                    val all = loadRevisionNotes()
                    all.put(JSONObject().put("topic", name).put("body", body).put("created", System.currentTimeMillis()))
                    prefs.edit().putString("revision_notes", all.toString()).apply()
                    renderRevisionNotes()
                    Toast.makeText(this, "Revision notes saved on this device.", Toast.LENGTH_SHORT).show()
                }
            }.show()
    }

    private fun renderRevisionNotes() {
        revisionContainer.removeAllViews()
        val notes = loadRevisionNotes()
        if (notes.length() == 0) {
            revisionContainer.addView(text("No revision notes saved yet.", 13, Color.LTGRAY, false))
            return
        }
        for (i in notes.length() - 1 downTo 0) {
            val item = notes.optJSONObject(i) ?: continue
            val topic = item.optString("topic", "Untitled topic")
            val body = item.optString("body", "")
            val card = TextView(this).apply {
                text = "$topic\n${body.take(150)}${if (body.length > 150) "…" else ""}"
                textSize = 14f; setTextColor(Color.WHITE); setPadding(dp(14), dp(14), dp(14), dp(14))
                setBackgroundColor(Color.rgb(19, 29, 48))
            }
            card.setOnClickListener { showRevisionNote(topic, body, i) }
            revisionContainer.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
    }

    private fun showRevisionNote(topic: String, body: String, index: Int) {
        AlertDialog.Builder(this).setTitle(topic).setMessage(body)
            .setNeutralButton("MAKE QUIZ") { _, _ -> runRevisionQuiz(topic, body) }
            .setNegativeButton("DELETE") { _, _ ->
                val all = loadRevisionNotes()
                if (index in 0 until all.length()) all.remove(index)
                prefs.edit().putString("revision_notes", all.toString()).apply()
                renderRevisionNotes()
            }.setPositiveButton("CLOSE", null).show()
    }

    private fun showRevisionQuizPicker() {
        val all = loadRevisionNotes()
        if (all.length() == 0) {
            Toast.makeText(this, "Create revision notes first.", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = Array(all.length()) { i -> all.optJSONObject(i)?.optString("topic", "Untitled") ?: "Untitled" }
        AlertDialog.Builder(this).setTitle("Choose a topic to practise")
            .setItems(labels) { _, which ->
                val item = all.optJSONObject(which) ?: return@setItems
                runRevisionQuiz(item.optString("topic", "Study quiz"), item.optString("body", ""))
            }.show()
    }

    private fun runRevisionQuiz(topic: String, body: String) {
        val stopWords = setOf("which", "there", "their", "these", "those", "about", "because", "through", "between", "where", "when", "while", "after", "before", "being", "other", "every", "under", "over", "from", "with", "that", "this", "have", "were", "will", "would", "could", "should", "into", "also", "than", "then")
        val questions = body.split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim() }.filter { it.split(Regex("\\s+")).size >= 5 }
            .mapNotNull { sentence ->
                val answer = Regex("[A-Za-z][A-Za-z-]{4,}").findAll(sentence)
                    .map { it.value.trim('-', ' ') }
                    .filter { it.length >= 5 && it.lowercase(Locale.ROOT) !in stopWords }
                    .maxByOrNull { it.length } ?: return@mapNotNull null
                val question = sentence.replace(Regex("\\b${Regex.escape(answer)}\\b", RegexOption.IGNORE_CASE), "________")
                if (question == sentence) null else Pair(question, answer)
            }.distinctBy { it.first }.take(8)
        if (questions.isEmpty()) {
            AlertDialog.Builder(this).setTitle("Not enough material")
                .setMessage("Add a few complete sentences with key terms to this topic, then try again.")
                .setPositiveButton("OK", null).show()
            return
        }
        var index = 0
        fun showQuestion() {
            if (index >= questions.size) {
                AlertDialog.Builder(this).setTitle("Practice complete")
                    .setMessage("You reviewed ${questions.size} questions from $topic. Re-read the notes and try again to reinforce recall.")
                    .setPositiveButton("DONE", null).show()
                return
            }
            val pair = questions[index]
            AlertDialog.Builder(this).setTitle("$topic • ${index + 1}/${questions.size}")
                .setMessage(pair.first)
                .setNeutralButton("SHOW ANSWER") { _, _ ->
                    AlertDialog.Builder(this).setTitle("Answer").setMessage(pair.second)
                        .setPositiveButton(if (index + 1 < questions.size) "NEXT" else "FINISH") { _, _ -> index++; showQuestion() }
                        .show()
                }.setNegativeButton("SKIP") { _, _ -> index++; showQuestion() }
                .setPositiveButton("CLOSE", null).show()
        }
        showQuestion()
    }
    private fun renderSavedFlowcharts() {
        savedContainer.removeAllViews(); val data = loadFlowcharts()
        if (data.length() == 0) { savedContainer.addView(text("No flowcharts saved yet.", 13, Color.LTGRAY, false)); return }
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue; val title = item.optString("title", "Untitled"); val steps = item.optJSONArray("steps") ?: JSONArray()
            val card = TextView(this).apply { text = title + "\n" + (0 until steps.length()).joinToString("  →  ") { steps.optString(it) }; textSize = 14f; setTextColor(Color.WHITE); setPadding(dp(14), dp(14), dp(14), dp(14)); setBackgroundColor(Color.rgb(19, 29, 48)) }
            card.setOnClickListener { showFlowchart(title, steps) }
            savedContainer.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
    }
    private fun showFlowchart(title: String, steps: JSONArray) {
        val body = (0 until steps.length()).joinToString("\n\n↓\n\n") { "${it + 1}. ${steps.optString(it)}" }
        AlertDialog.Builder(this).setTitle(title).setMessage(body).setPositiveButton("DONE", null).show()
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    override fun onDestroy() { timer?.cancel(); super.onDestroy() }
}
