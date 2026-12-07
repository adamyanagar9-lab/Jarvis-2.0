package com.blurr.voice

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/** Safe game launcher. Android does not allow ordinary apps to force-stop other apps. */
class GamingModeActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("jarvis_gaming_mode", MODE_PRIVATE) }
    private lateinit var gameList: LinearLayout
    private lateinit var selectedLabel: TextView
    private data class Game(val label: String, val packageName: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        renderGames()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(Color.rgb(8, 13, 27))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(text("GAMING MODE", 25, Color.WHITE, true))
        content.addView(text("Choose a game and launch it directly", 14, Color.LTGRAY, false).apply {
            setPadding(0, dp(4), 0, dp(20))
        })
        content.addView(text("SELECTED GAME", 12, Color.CYAN, true))
        selectedLabel = text("No game selected", 16, Color.WHITE, true).apply {
            setPadding(0, dp(10), 0, dp(12))
        }
        content.addView(selectedLabel)
        content.addView(button("LAUNCH SELECTED GAME") { launchSelectedGame() })
        content.addView(text("INSTALLED GAMES", 12, Color.CYAN, true).apply {
            setPadding(0, dp(26), 0, dp(8))
        })
        gameList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(gameList)
        content.addView(text("PERFORMANCE NOTES", 12, Color.CYAN, true).apply {
            setPadding(0, dp(26), 0, dp(8))
        })
        content.addView(text(
            "JARVIS can open your chosen game, but Android does not let a normal app force-stop all other apps or magically increase CPU/GPU speed. For best results, close unused apps yourself, keep the phone cool, and use your phone's built-in Game Turbo/Game Space if available.",
            13, Color.LTGRAY, false
        ))
        content.addView(button("OPEN ANDROID GAME SETTINGS") {
            try {
                startActivity(Intent("android.settings.GAME_SETTINGS"))
            } catch (_: Exception) {
                Toast.makeText(this, "Game settings aren't available on this Android version.", Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(button("CLOSE GAMING MODE") { finish() })
        setContentView(root)
    }

    private fun renderGames() {
        gameList.removeAllViews()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val games = packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val appInfo = info.activityInfo.applicationInfo
                val label = info.loadLabel(packageManager)?.toString() ?: return@mapNotNull null
                val pkg = appInfo.packageName
                if (pkg == packageName) null else Game(label, pkg)
            }
            .distinctBy { it.packageName }
            .filter { game ->
                // Prefer apps identified by Android as games; include common game-category metadata.
                try {
                    val app = packageManager.getApplicationInfo(game.packageName, 0)
                    (app.flags and android.content.pm.ApplicationInfo.FLAG_IS_GAME) != 0
                } catch (_: Exception) { false }
            }
            .sortedBy { it.label.lowercase() }

        if (games.isEmpty()) {
            gameList.addView(text("No apps marked as games were detected. You can still launch a game from your normal app drawer.", 13, Color.LTGRAY, false))
            selectedLabel.text = "No game detected"
            return
        }

        val savedPackage = prefs.getString("selected_game_package", null)
        val chosen = games.firstOrNull { it.packageName == savedPackage } ?: games.first()
        selectedLabel.text = chosen.label
        games.forEach { game ->
            val item = button(game.label) { selectGame(game) }
            item.gravity = Gravity.CENTER_VERTICAL
            gameList.addView(item)
        }
    }

    private fun selectGame(game: Game) {
        prefs.edit().putString("selected_game_package", game.packageName).putString("selected_game_label", game.label).apply()
        selectedLabel.text = game.label
        Toast.makeText(this, "${game.label} selected.", Toast.LENGTH_SHORT).show()
    }

    private fun launchSelectedGame() {
        val pkg = prefs.getString("selected_game_package", null)
        if (pkg.isNullOrBlank()) {
            Toast.makeText(this, "Select a game first.", Toast.LENGTH_SHORT).show()
            return
        }
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) {
            Toast.makeText(this, "That game can't be launched. Select another one.", Toast.LENGTH_SHORT).show()
            return
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(launch)
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(22, 83, 112))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(8) }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
