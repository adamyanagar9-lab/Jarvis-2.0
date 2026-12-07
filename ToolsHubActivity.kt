package com.blurr.voice

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.blurr.voice.intents.IntentRegistry

/** A small, offline-capable launcher for the safe Android intents already supported by JARVIS. */
class ToolsHubActivity : AppCompatActivity() {
    private val cyan = Color.rgb(80, 220, 255)
    private val panel = Color.rgb(19, 29, 48)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Tools & Extra Abilities"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(24))
            setBackgroundColor(Color.rgb(7, 13, 25))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)

        root.addView(label("TOOLS & EXTRA ABILITIES", 22, Color.WHITE, true))
        root.addView(label("Quick actions using Android's built-in apps. JARVIS prepares the action; you stay in control of sending or calling.", 14, Color.LTGRAY, false).apply { setPadding(0, dp(8), 0, dp(18)) })
        tool(root, "OPEN WEBSITE", "Open a valid HTTP or HTTPS address in your browser") { ask("Website address", "https://example.com") { raw ->
            val value = raw.trim().let { if (!it.contains("://")) "https://$it" else it }
            val uri = runCatching { Uri.parse(value) }.getOrNull()
            if (uri?.scheme !in listOf("http", "https") || uri?.host.isNullOrBlank()) toast("Enter a valid website address.")
            else launch(Intent(Intent.ACTION_VIEW, uri))
        } }
        tool(root, "OPEN PHONE DIALER", "Prefill a number; this does not place a call") { ask("Phone number", "") { raw ->
            val number = raw.trim()
            if (!number.matches(Regex("[+0-9() .-]{3,25}"))) toast("Check the phone number.")
            else launch(IntentRegistry.findByName(this, "Dial")?.buildIntent(this, mapOf("phone_number" to number)))
        } }
        tool(root, "COMPOSE EMAIL", "Prepare an email in your installed mail app; review and send it yourself") { composeEmail() }
        tool(root, "SHARE TEXT", "Open Android's share sheet with text you choose") { ask("Text to share", "") { raw ->
            if (raw.isBlank()) toast("Enter some text first.")
            else launch(IntentRegistry.findByName(this, "ShareText")?.buildIntent(this, mapOf("text" to raw, "chooser_title" to "Share using")))
        } }
        tool(root, "COPY TO CLIPBOARD", "Copy text so you can paste it into another app") { ask("Text to copy", "") { raw ->
            if (raw.isBlank()) toast("Enter some text first.") else {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("JARVIS text", raw))
                toast("Copied to clipboard.")
            }
        } }
        root.addView(label("SAFETY", 13, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) })
        root.addView(label("Calls are not placed automatically. Emails and messages are never sent automatically. Android shows the target app or share sheet so you can review the details before continuing.", 13, Color.LTGRAY, false))
    }

    private fun composeEmail() {
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val to = EditText(this).apply { hint = "Recipient email (optional)"; inputType = 33 }
        val subject = EditText(this).apply { hint = "Subject" }
        val body = EditText(this).apply { hint = "Message"; minLines = 4; gravity = Gravity.TOP }
        form.addView(to); form.addView(subject); form.addView(body)
        AlertDialog.Builder(this).setTitle("Compose email").setView(form)
            .setNegativeButton("CANCEL", null).setPositiveButton("OPEN MAIL APP") { _, _ ->
                val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    if (to.text.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(to.text.toString().trim()))
                    putExtra(Intent.EXTRA_SUBJECT, subject.text.toString())
                    putExtra(Intent.EXTRA_TEXT, body.text.toString())
                }
                launch(emailIntent)
            }.show()
    }

    private fun ask(title: String, hint: String, onValue: (String) -> Unit) {
        val input = EditText(this).apply { this.hint = hint; setPadding(dp(20), dp(12), dp(20), dp(12)) }
        AlertDialog.Builder(this).setTitle(title).setView(input)
            .setNegativeButton("CANCEL", null).setPositiveButton("CONTINUE") { _, _ -> onValue(input.text.toString()) }.show()
    }

    private fun tool(root: LinearLayout, name: String, description: String, action: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setBackgroundColor(panel)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        card.addView(label(name, 15, cyan, true))
        card.addView(label(description, 12, Color.LTGRAY, false).apply { setPadding(0, dp(5), 0, 0) })
        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun launch(intent: Intent?) {
        if (intent == null) { toast("This action could not be prepared."); return }
        try {
            if (intent.resolveActivity(packageManager) == null) toast("No compatible app is installed.")
            else startActivity(intent)
        } catch (_: Exception) { toast("Couldn't open the selected app.") }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
