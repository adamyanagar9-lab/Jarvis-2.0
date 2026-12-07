package com.blurr.voice

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Full-screen interruption shown only for apps the user explicitly selected. */
class StudyAppBlockedActivity : Activity() {
    companion object { const val EXTRA_PACKAGE_NAME = "blocked_package_name" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("jarvis_study_mode", MODE_PRIVATE)
        val blockedPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val appLabel = try {
            val info = packageManager.getApplicationInfo(blockedPackage, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) { "This app" }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(8, 13, 27))
        }
        root.addView(TextView(this).apply {
            text = "FOCUS SESSION ACTIVE"
            textSize = 24f
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "$appLabel is paused while you study."
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        })
        root.addView(Button(this).apply {
            text = "RETURN TO STUDY MODE"
            setOnClickListener {
                startActivity(android.content.Intent(this@StudyAppBlockedActivity, StudyModeActivity::class.java).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                })
                finish()
            }
        })
        root.addView(Button(this).apply {
            text = "END FOCUS AND UNBLOCK"
            setOnClickListener {
                prefs.edit().putBoolean("app_blocking_enabled", false).apply()
                Toast.makeText(this@StudyAppBlockedActivity, "App blocking stopped.", Toast.LENGTH_SHORT).show()
                finish()
            }
        })
        setContentView(root)
    }
}
