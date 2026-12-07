package com.blurr.voice

import android.app.AlertDialog
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/** Uses Android Do Not Disturb with explicit user-granted notification policy access. */
class MovieModeActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("jarvis_movie_mode", MODE_PRIVATE) }
    private lateinit var status: TextView
    private val notificationManager by lazy { getSystemService(NotificationManager::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        refreshStatus()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(Color.rgb(8, 13, 27))
        }
        root.addView(text("MOVIE MODE", 25, Color.WHITE, true))
        root.addView(text("Enjoy your movie without notification interruptions", 14, Color.LTGRAY, false).apply {
            setPadding(0, dp(6), 0, dp(22))
        })
        status = text("Checking notification access…", 15, Color.CYAN, true).apply {
            setPadding(0, dp(12), 0, dp(18))
        }
        root.addView(status)
        root.addView(button("ENABLE MOVIE MODE") { enableMovieMode() })
        root.addView(button("DISABLE MOVIE MODE") { disableMovieMode() })
        root.addView(button("OPEN DND SETTINGS") { openDndSettings() })
        root.addView(text(
            "Movie Mode uses Android Do Not Disturb. Depending on your DND settings, it may silence calls, alarms, and other alerts too. JARVIS restores the previous interruption mode when you turn Movie Mode off, provided notification policy access remains enabled.",
            13, Color.LTGRAY, false
        ).apply { setPadding(0, dp(22), 0, 0) })
        val spacer = View(this)
        root.addView(spacer, LinearLayout.LayoutParams(1, 0, 1f))
        root.addView(button("CLOSE MOVIE MODE") { finish() })
        setContentView(root)
    }

    private fun enableMovieMode() {
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            AlertDialog.Builder(this)
                .setTitle("Allow Do Not Disturb access")
                .setMessage("Android requires you to grant JARVIS notification policy access before it can enable Movie Mode. You can revoke this permission any time in system settings.")
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("OPEN SETTINGS") { _, _ -> openDndSettings() }
                .show()
            return
        }
        if (!prefs.getBoolean("movie_mode_active", false)) {
            prefs.edit().putInt("previous_filter", notificationManager.currentInterruptionFilter).apply()
        }
        try {
            notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            prefs.edit().putBoolean("movie_mode_active", true).apply()
            Toast.makeText(this, "Movie Mode enabled.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android denied Do Not Disturb access.", Toast.LENGTH_LONG).show()
        }
        refreshStatus()
    }

    private fun disableMovieMode() {
        if (!prefs.getBoolean("movie_mode_active", false)) {
            refreshStatus()
            return
        }
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            Toast.makeText(this, "Grant notification policy access again to restore the previous DND mode.", Toast.LENGTH_LONG).show()
            openDndSettings()
            return
        }
        val previous = prefs.getInt("previous_filter", NotificationManager.INTERRUPTION_FILTER_ALL)
        try {
            notificationManager.setInterruptionFilter(previous)
            prefs.edit().putBoolean("movie_mode_active", false).apply()
            Toast.makeText(this, "Previous notification mode restored.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android denied the DND change.", Toast.LENGTH_LONG).show()
        }
        refreshStatus()
    }

    private fun openDndSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun refreshStatus() {
        val active = prefs.getBoolean("movie_mode_active", false)
        val access = notificationManager.isNotificationPolicyAccessGranted
        status.text = when {
            active && access -> "Movie Mode is ON • Do Not Disturb active"
            active -> "Movie Mode needs access to restore your previous DND mode"
            access -> "Ready • Notification policy access granted"
            else -> "Permission needed • DND access is currently off"
        }
        status.setTextColor(if (active && access) Color.GREEN else Color.CYAN)
    }

    override fun onResume() { super.onResume(); if (::status.isInitialized) refreshStatus() }
    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(22, 83, 112)); setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) }
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
