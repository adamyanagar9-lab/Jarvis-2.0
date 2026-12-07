package com.blurr.voice.v2.actions

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** A clear, per-action approval screen. Closing the screen is treated as denial. */
class ActionApprovalActivity : Activity() {
    companion object {
        const val EXTRA_REQUEST_ID = "approval_request_id"
        const val EXTRA_DESCRIPTION = "approval_description"
    }

    private var requestId: String? = null
    private var decided = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestId = intent.getStringExtra(EXTRA_REQUEST_ID)
        val description = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()
        if (requestId.isNullOrBlank()) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(0xFF101827.toInt())
        }
        val title = TextView(this).apply {
            text = "JARVIS needs your approval"
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val detail = TextView(this).apply {
            text = "$description\n\nOnly approve this if you recognise and want this action."
            textSize = 16f
            setTextColor(0xFFD6E2F0.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 28)
        }
        val approve = Button(this).apply {
            text = "Approve once"
            setOnClickListener { decide(true) }
        }
        val deny = Button(this).apply {
            text = "Deny"
            setOnClickListener { decide(false) }
        }
        root.addView(title, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(detail, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(approve, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(deny, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
    }

    private fun decide(approved: Boolean) {
        if (decided) return
        decided = true
        requestId?.let { ActionApprovalGate.setDecision(this, it, approved) }
        finish()
    }

    override fun onBackPressed() {
        decide(false)
    }

    override fun onDestroy() {
        if (!decided) requestId?.let { ActionApprovalGate.setDecision(this, it, false) }
        super.onDestroy()
    }
}
