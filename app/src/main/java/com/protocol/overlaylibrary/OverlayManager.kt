package com.protocol.overlaylibrary // Verify Package Name

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.judemanutd.autostarter.AutoStartPermissionHelper // OEM Helper

object OverlayManager {

    // --- Public API ---

    fun startService(context: Context) {
        // 1. Check Overlay Permission
        if (!hasOverlayPermission(context)) {
            requestOverlayPermission(context)
            return
        }

        // 2. Check OEM Auto-Start (Xiaomi/Oppo/Vivo fix)
        // This opens the "Auto Start" settings if needed on Chinese phones
        // We only do this once preferably, but for safety we check here.
        AutoStartPermissionHelper.getInstance().getAutoStartPermission(context)

        // 3. Start the Service
        val intent = Intent(context, OverlayService::class.java)
        // We don't need an action here, just start it to keep it alive
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopService(context: Context) {
        val intent = Intent(context, OverlayService::class.java)
        intent.action = OverlayService.ACTION_STOP
        context.startService(intent)
    }

    fun showOverlay(context: Context) {
        if (!hasOverlayPermission(context)) {
            requestOverlayPermission(context)
            return
        }
        val intent = Intent(context, OverlayService::class.java)
        intent.action = OverlayService.ACTION_SHOW
        context.startService(intent)
    }

    fun hideOverlay(context: Context) {
        val intent = Intent(context, OverlayService::class.java)
        intent.action = OverlayService.ACTION_HIDE
        context.startService(intent)
    }

    // --- Helper Logic ---

    fun hasOverlayPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    private fun requestOverlayPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
    }
}