// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Craig M (M9XDT)
package com.m9xdt.midland.universal

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.input.InputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Foreground diagnostic only. The host explicitly starts/stops it with the test screen.
 * Exported legacy broadcasts are observable by design and may be forged by other apps.
 * Never connect the observations to transmitter control. No intent extras are read.
 */
class AndroidPttProbe(context: Context) : InputManager.InputDeviceListener {
    private val app = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val inputManager = app.getSystemService(InputManager::class.java)
    private val recorder = PttDiagnostics()
    val active: Boolean get() = recorder.active
    val samples: List<PttSample> get() = recorder.samples
    val heldSources: Set<PttSource> get() = recorder.heldSources

    private fun mainThread() = check(Looper.myLooper() == Looper.getMainLooper()) {
        "Use AndroidPttProbe on the main thread"
    }
    private fun now() = SystemClock.uptimeMillis()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!active) return
            val action = intent.action ?: return
            val signal = PublishedPttProfiles.broadcast(action) ?: return
            val family = if (action.startsWith("com.zello.")) "zello-unverified" else "openpoc-unverified"
            recorder.record(PttSource(PttTransport.BROADCAST, family, signal.button), signal.edge, now())
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Suppress("DEPRECATION")
    fun start() {
        mainThread()
        if (active) return
        val filter = IntentFilter().apply { PublishedPttProfiles.broadcastActions.forEach { addAction(it) } }
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        else app.registerReceiver(receiver, filter)
        try {
            inputManager?.registerInputDeviceListener(this, handler)
            recorder.start()
        } catch (failure: Exception) {
            app.unregisterReceiver(receiver)
            throw failure
        }
    }

    fun stop() {
        mainThread()
        if (!active) return
        recorder.stop(now())
        try { inputManager?.unregisterInputDeviceListener(this) }
        finally { app.unregisterReceiver(receiver) }
    }

    /** Forward from Activity.dispatchKeyEvent or an already-owned media session. Never consumes keys. */
    fun observeKey(event: KeyEvent, media: Boolean = false): PttSample? {
        mainThread()
        if (!active || event.deviceId < 0 || event.device?.isVirtual != false) return null
        val edge = when (event.action) {
            KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0 && !event.isCanceled) PttEdge.DOWN else return null
            KeyEvent.ACTION_UP -> if (event.isCanceled) PttEdge.CANCEL else PttEdge.UP
            else -> return null
        }
        val source = PttSource(
            if (media) PttTransport.ANDROID_MEDIA else PttTransport.ANDROID_KEY,
            "input-${event.deviceId}", "key-${event.keyCode}/scan-${event.scanCode}"
        )
        return recorder.record(source, edge, now())
    }

    override fun onInputDeviceAdded(deviceId: Int) = Unit
    override fun onInputDeviceChanged(deviceId: Int) = cancelDevice(deviceId)
    override fun onInputDeviceRemoved(deviceId: Int) = cancelDevice(deviceId)

    private fun cancelDevice(deviceId: Int) {
        val endpoint = "input-$deviceId"
        recorder.cancelEndpoint(PttTransport.ANDROID_KEY, endpoint, now())
        recorder.cancelEndpoint(PttTransport.ANDROID_MEDIA, endpoint, now())
    }
}
