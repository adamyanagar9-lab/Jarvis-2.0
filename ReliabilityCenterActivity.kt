package com.blurr.voice

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

/** Local-only diagnostics. The report intentionally excludes account data, identifiers and API keys. */
class ReliabilityCenterActivity : AppCompatActivity() {
    private val cyan = 0xFF50DCFF.toInt()
    private val background = 0xFF070D19.toInt()
    private val panel = 0xFF131D30.toInt()
    private lateinit var reportView: TextView
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Reliability & Privacy"
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(24))
            setBackgroundColor(background)
        }
        setContentView(ScrollView(this).apply { addView(root) })
        root.addView(label("RELIABILITY CENTER", 22, android.graphics.Color.WHITE, true))
        root.addView(label("On-device health checks. Nothing on this screen is uploaded automatically.", 13, 0xFFCCD5E3.toInt(), false).apply { setPadding(0, dp(8), 0, dp(16)) })
        reportView = label("", 14, android.graphics.Color.WHITE, false).apply {
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(panel)
        }
        root.addView(reportView)
        root.addView(action("REFRESH CHECKS") { refreshReport() })
        root.addView(action("SHARE DIAGNOSTIC REPORT") { shareReport() })
        root.addView(label("PRIVACY", 13, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) })
        root.addView(label("The report contains app version, Android version, approximate memory/storage availability, connection type and permission status. It excludes your name, phone number, contacts, messages, location, saved memories and API keys. Sharing happens only when you tap Share.", 13, 0xFFCCD5E3.toInt(), false))
        refreshReport()
    }

    override fun onResume() {
        super.onResume()
        if (::reportView.isInitialized) refreshReport()
    }

    private fun refreshReport() {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)
        val runtime = Runtime.getRuntime()
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeStorage = stat.availableBytes
        val totalStorage = stat.totalBytes
        val batteryIntent = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val battery = if (level >= 0 && scale > 0) "${level * 100 / scale}%" else "Unavailable"
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName ?: "Unknown" }.getOrDefault("Unknown")
        val report = buildString {
            appendLine("APP VERSION     $version")
            appendLine("ANDROID         ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
            appendLine("BATTERY         $battery")
            appendLine("AVAILABLE RAM   ${formatBytes(memory.availMem)} / ${formatBytes(memory.totalMem)}")
            appendLine("APP HEAP        ${formatBytes(runtime.totalMemory() - runtime.freeMemory())} used / ${formatBytes(runtime.maxMemory())} max")
            appendLine("FREE STORAGE    ${formatBytes(freeStorage)} / ${formatBytes(totalStorage)}")
            appendLine("NETWORK         ${networkStatus()}")
            appendLine()
            appendLine("PERMISSIONS")
            appendLine("Microphone      ${if (hasPermission(android.Manifest.permission.RECORD_AUDIO)) "Granted" else "Not granted"}")
            appendLine("Notifications   ${if (android.os.Build.VERSION.SDK_INT < 33 || hasPermission(android.Manifest.permission.POST_NOTIFICATIONS)) "Granted / not required" else "Not granted"}")
            appendLine("Overlay         ${if (Settings.canDrawOverlays(this@ReliabilityCenterActivity)) "Granted" else "Not granted"}")
            appendLine("Accessibility   ${if (isAccessibilityEnabled()) "Enabled" else "Not enabled"}")
            appendLine("Notification listener ${if (isNotificationListenerEnabled()) "Enabled" else "Not enabled"}")
            appendLine()
            append("Checks are informational; Android may limit background work to protect battery and performance.")
        }
        reportView.text = report
        cachedReport = report
    }

    private var cachedReport: String = ""

    private fun shareReport() {
        if (cachedReport.isBlank()) refreshReport()
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "JARVIS diagnostic report")
            putExtra(Intent.EXTRA_TEXT, cachedReport)
        }
        startActivity(Intent.createChooser(send, "Share diagnostic report"))
    }

    private fun networkStatus(): String {
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return "Offline"
        val caps = manager.getNetworkCapabilities(network) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { it.equals("$packageName/${packageName}.ScreenInteractionService", true) || it.contains("$packageName/", true) && it.contains("ScreenInteractionService", true) }
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return enabled.split(':').any { it.contains(packageName, true) }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unit = -1
        do { value /= 1024.0; unit++ } while (value >= 1024 && unit < units.lastIndex)
        return String.format(Locale.US, "%.1f %s", value, units[unit])
    }

    private fun action(text: String, click: () -> Unit) = TextView(this).apply {
        this.text = text; textSize = 14f; setTextColor(android.graphics.Color.WHITE)
        gravity = android.view.Gravity.CENTER; setPadding(dp(12), dp(14), dp(12), dp(14))
        setBackgroundColor(0xFF17324A.toInt()); isClickable = true; isFocusable = true
        setOnClickListener { click() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
