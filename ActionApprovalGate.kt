package com.blurr.voice.v2.actions

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import com.blurr.voice.ScreenInteractionService
import kotlinx.coroutines.delay
import java.util.UUID

/** Fail-closed approval and Accessibility permission checks for agent actions. */
object ActionApprovalGate {
    private const val PREFS = "jarvis_action_approvals"
    private const val KEY_PREFIX = "approval_"
    private const val TIMEOUT_MS = 60_000L

    fun hasAccessibilityPermission(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val expected = android.content.ComponentName(context, ScreenInteractionService::class.java)
            .flattenToString()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    suspend fun requestApproval(context: Context, description: String): Boolean {
        val id = UUID.randomUUID().toString()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_PREFIX + id, "pending").apply()
        return try {
            val intent = Intent(context, ActionApprovalActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(ActionApprovalActivity.EXTRA_REQUEST_ID, id)
                putExtra(ActionApprovalActivity.EXTRA_DESCRIPTION, description)
            }
            context.startActivity(intent)
            var elapsed = 0L
            while (elapsed < TIMEOUT_MS) {
                when (prefs.getString(KEY_PREFIX + id, "pending")) {
                    "approved" -> return true
                    "denied" -> return false
                }
                delay(250)
                elapsed += 250
            }
            false
        } catch (_: Exception) {
            false
        } finally {
            prefs.edit().remove(KEY_PREFIX + id).apply()
        }
    }

    fun setDecision(context: Context, requestId: String, approved: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PREFIX + requestId, if (approved) "approved" else "denied").apply()
    }
}
