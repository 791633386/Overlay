package com.protocol.overlaylibrary

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var isOverlayVisible = false

    // Safety Logic
    private val handler = Handler(Looper.getMainLooper())
    private val longPressDuration = 3000L // 3 Seconds
    private var dismissRunnable: Runnable? = null

    companion object {
        const val CHANNEL_ID = "overlay_service_channel"
        const val ACTION_SHOW = "ACTION_SHOW"
        const val ACTION_HIDE = "ACTION_HIDE"
        const val ACTION_STOP = "ACTION_STOP"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(1, createNotification())
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, createNotification()) // Refresh UI state

        if (intent == null) return START_STICKY

        when (intent.action) {
            ACTION_SHOW -> showOverlay()
            ACTION_HIDE -> hideOverlay()
            ACTION_STOP -> stopSelf()
        }
        return START_STICKY
    }

    private fun showOverlay() {
        if (isOverlayVisible) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Permission missing", Toast.LENGTH_SHORT).show()
            return
        }

        // Inflate the 85% View
        overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_view, null)

        // --- SPECIFIC TRIGGER ZONE LOGIC ---
        // Only the top-right corner triggers the countdown.
        val triggerZone = overlayView!!.findViewById<View>(R.id.dismiss_trigger)

        dismissRunnable = Runnable {
            Toast.makeText(this, "Manual Override: Dismissing...", Toast.LENGTH_SHORT).show()
            hideOverlay()
        }

        triggerZone.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    // Start Timer
                    handler.postDelayed(dismissRunnable!!, longPressDuration)
                    v.performClick()
                    v.alpha = 0.5f // Visual feedback (optional)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    // Cancel Timer
                    handler.removeCallbacks(dismissRunnable!!)
                    v.alpha = 1.0f // Reset feedback
                }
            }
            true
        }
        // -----------------------------------

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, // Allows Nav Bar usage
            PixelFormat.TRANSLUCENT
        )

        try {
            windowManager?.addView(overlayView, layoutParams)
            isOverlayVisible = true
            startForeground(1, createNotification())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun hideOverlay() {
        if (!isOverlayVisible || overlayView == null) return
        try {
            windowManager?.removeView(overlayView)
            overlayView = null
            isOverlayVisible = false
            startForeground(1, createNotification())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        hideOverlay()
    }

    private fun createNotification(): Notification {
        val channelId = CHANNEL_ID
        val channelName = "Overlay Controls"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_LOW)
            channel.lightColor = Color.BLUE
            channel.lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            val service = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            service.createNotificationChannel(channel)
        }

        val showIntent = Intent(this, OverlayService::class.java).apply { action = ACTION_SHOW }
        val showPending = PendingIntent.getService(this, 0, showIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val hideIntent = Intent(this, OverlayService::class.java).apply { action = ACTION_HIDE }
        val hidePending = PendingIntent.getService(this, 1, hideIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val stopIntent = Intent(this, OverlayService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(this, 2, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val builder = NotificationCompat.Builder(this, channelId)
            .setOngoing(true)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Overlay Module")
            .setContentText(if (isOverlayVisible) "Shield is ACTIVE" else "Ready")
            .setPriority(NotificationManager.IMPORTANCE_MIN)
            .setCategory(Notification.CATEGORY_SERVICE)

        if (isOverlayVisible) {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "HIDE", hidePending)
        } else {
            builder.addAction(android.R.drawable.ic_menu_view, "SHOW", showPending)
        }

        builder.addAction(android.R.drawable.ic_delete, "STOP", stopPending)

        return builder.build()
    }
}