package com.protocol.overlaylibrary // Verify this matches your package name

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1. ANDROID 13 FIX: Request Notification Permission immediately
        // This is required for the "Show/Hide" buttons in the notification shade
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        // 2. BATTERY FIX: Request to Ignore Battery Optimizations
        // Prevents Samsung/OneUI from putting the app to "Sleep" and killing the service
        requestBatteryExemption()

        // --- BUTTON LISTENERS ---

        findViewById<Button>(R.id.btn_start_service).setOnClickListener {
            // New logic: Check permission with Guidance Dialog first
            checkOverlayPermissionAndStart()
        }

        findViewById<Button>(R.id.btn_show_overlay).setOnClickListener {
            OverlayManager.showOverlay(this)
        }

        findViewById<Button>(R.id.btn_hide_overlay).setOnClickListener {
            OverlayManager.hideOverlay(this)
        }

        findViewById<Button>(R.id.btn_stop_service).setOnClickListener {
            OverlayManager.stopService(this)
        }
    }

    /**
     * Checks if Overlay Permission is granted.
     * If NOT granted, shows a Guidance Dialog (crucial for Pixel/Android 13+)
     * before redirecting the user to Settings.
     */
    private fun checkOverlayPermissionAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            // Show Guidance Dialog
            AlertDialog.Builder(this)
                .setTitle("Permission Required")
                .setMessage("To use the Shield, you must allow 'Display over other apps'.\n\n" +
                        "⚠️ IMPORTANT FOR ANDROID 13+:\n" +
                        "If the toggle is greyed out/blocked:\n" +
                        "1. Go to Phone Settings -> Apps -> OverlayLibrary.\n" +
                        "2. Tap the 3 dots (top right) -> 'Allow restricted settings'.\n" +
                        "3. Then come back here and enable the toggle.")
                .setPositiveButton("Open Settings") { _, _ ->
                    // Open the System Overlay Settings
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                }
                .setNegativeButton("Cancel", null)
                .show()
        } else {
            // Permission already granted, start the engine immediately
            OverlayManager.startService(this)
        }
    }

    private fun requestBatteryExemption() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent()
            val packageName = packageName
            val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                intent.action = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            }
        }
    }

    // Handle Permission Result for Notifications
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notifications Enabled - Controls will work", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Permission Denied! Overlay controls won't show.", Toast.LENGTH_LONG).show()
            }
        }
    }
}