// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Craig M (M9XDT)
package com.m9xdt.pttprobe

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.m9xdt.midland.universal.AndroidPttProbe
import com.m9xdt.midland.universal.PttOutcome

/** Local, foreground-only hardware observation. No radio client, network or audio permissions. */
class ProbeActivity : Activity() {
    private lateinit var probe: AndroidPttProbe
    private lateinit var status: TextView
    private lateinit var reportView: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private val handler = Handler(Looper.getMainLooper())
    private val raw = ArrayDeque<String>()
    private var started = 0L
    private var note = "Ready"
    private val refresh = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            render()
            handler.postDelayed(this, 250)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        probe = AndroidPttProbe(this)
        val outer = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        outer.addView(layout)
        setContentView(outer)
        fun text(value: String, size: Float): TextView = TextView(this).apply {
            text = value
            textSize = size
            layout.addView(this)
        }
        text("M9XDT Universal PTT Probe", 21f)
        text("Offline tester • no transmission • Android 7+", 14f)
        text(deviceLine(), 13f)
        text("Close other PTT apps. Start, press and release the wired PTT several times, then Stop and Copy report. Test programmable buttons separately.", 15f)
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        layout.addView(controls)
        fun control(label: String, click: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { click() }
            controls.addView(this, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        startButton = control("Start") { startCapture() }
        stopButton = control("Stop") { stopCapture("Stopped") }
        control("Copy") {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("PTT diagnostic report", report()))
            Toast.makeText(this, "Report copied", Toast.LENGTH_SHORT).show()
        }
        status = text("", 16f)
        reportView = text("", 12f).apply {
            typeface = android.graphics.Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        render()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun deviceLine() = "${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | ABI ${Build.SUPPORTED_ABIS.joinToString()}"
    private fun elapsed() = if (started == 0L) 0L else SystemClock.uptimeMillis() - started
    private fun startCapture() {
        if (probe.active) return
        raw.clear()
        started = SystemClock.uptimeMillis()
        try {
            probe.start()
            note = "Listening — press and release PTT"
        } catch (e: Exception) {
            note = "Could not start: ${e.javaClass.simpleName}"
        }
        render()
    }

    private fun stopCapture(reason: String) {
        if (!::probe.isInitialized || !probe.active) return
        probe.stop()
        note = reason
        render()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (::probe.isInitialized && probe.active) {
            val device = event.device
            // Retain even keycode zero, unknown/virtual devices and repeats in the raw report.
            // Numeric IDs are session-local; no device descriptors or addresses are collected.
            if (raw.size == 128) raw.removeFirst()
            raw.addLast("+${elapsed()}ms action=${event.action} key=${event.keyCode} scan=${event.scanCode} id=${event.deviceId} repeat=${event.repeatCount} source=0x${event.source.toString(16)} cancelled=${event.isCanceled} virtual=${device?.isVirtual}")
            probe.observeKey(event)
            render()
        }
        return super.dispatchKeyEvent(event)
    }

    private fun report(): String = buildString {
        appendLine("M9XDT PTT Probe 0.1.0")
        appendLine(deviceLine())
        appendLine("Status: $note")
        appendLine("Matched pairs: ${probe.samples.count { it.outcome == PttOutcome.PAIRED }}; held: ${probe.heldSources.size}")
        appendLine("Normalized observations (broadcasts are unauthenticated):")
        for (sample in probe.samples) {
            appendLine("+${(sample.timeMs - started).coerceAtLeast(0)}ms ${sample.source.transport} ${sample.source.endpoint} ${sample.source.button} ${sample.edge} ${sample.outcome}" +
                (sample.holdMs?.let { " hold=${it}ms" } ?: ""))
        }
        appendLine("Raw Android key events (latest 128):")
        for (line in raw) appendLine(line)
    }

    private fun render() {
        if (!::status.isInitialized) return
        val summary = "$note | Pairs: ${probe.samples.count { it.outcome == PttOutcome.PAIRED }} | Held: ${probe.heldSources.size}"
        if (status.text.toString() != summary) status.text = summary
        startButton.isEnabled = !probe.active
        stopButton.isEnabled = probe.active
        val text = report()
        if (reportView.text.toString() != text) reportView.text = text
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(refresh)
        handler.post(refresh)
    }
    override fun onPause() {
        stopCapture("Paused — capture stopped")
        handler.removeCallbacks(refresh)
        super.onPause()
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) stopCapture("Focus lost — capture stopped")
    }
    override fun onDestroy() {
        stopCapture("Closed")
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
