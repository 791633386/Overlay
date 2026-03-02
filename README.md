# 🛡️ Android Overlay Module (System Shield)

## 📌 Overview
This module implements a persistent, system-wide **"Transparent Shield"** overlay designed to block touch interactions on underlying apps (e.g., YouTube, Browsers) while keeping system navigation (Home, Back, Recents) accessible. 

It is engineered for high stability across Android versions (up to Android 15/16) and includes specific workarounds for aggressive battery optimizations found on Samsung (OneUI) and Chinese OEMs (Xiaomi, Oppo, Vivo).

---

## 🚀 Features
* **Partial Screen Blocking:** Covers **85%** of the screen (centered), leaving a safe zone at the edges.
* **Touch Interception:** Consumes 100% of touch events on the overlay, preventing interaction with the app below.
* **System Navigation Safe:** Uses `FLAG_NOT_FOCUSABLE` to ensure Back, Home, and Recents buttons remain clickable.
* **Safety Dismissal:** Hidden **3-second long-press** trigger in the top-right corner to emergency close the shield.
* **Foreground Controls:** Notification with **SHOW / HIDE** buttons for quick toggling outside the app.
* **Orientation Support:** Automatically adapts layout changes between Portrait and Landscape modes.

---

## ⚙️ How it Works
The module uses a `Service` running in the foreground to attach a `View` directly to the `WindowManager`.

### 1. The Window Layer
We use `TYPE_APPLICATION_OVERLAY` (Android 8.0+) to draw above other applications.
* **Flags Used:** `FLAG_NOT_FOCUSABLE`
    * *Why?* This tells the OS, "Don't send key events (like Back button) to this window." This allows the System Navigation Bar to remain interactive while the screen content is blocked.
* **Layout Params:** `MATCH_PARENT` ensures the transparent root view covers the entire screen to catch stray touches.

### 2. The "Shield" Logic
* **Touch Blocking:** The root view is set to `clickable="true"`. Any touch inside the 85% shield or the transparent margin is consumed by our View and never passes through to the underlying app.
* **Safety Trigger:** A hidden view in the top-right corner listens for a continuous 3-second press to trigger the `hideOverlay()` function.

---

## 🔒 Permission Handling Notes

To ensure stability on modern Android (13+), this module handles three critical permission sets:

### 1. Display Over Other Apps (`SYSTEM_ALERT_WINDOW`)
* **Requirement:** Mandatory for drawing the overlay.
* **Behavior:** On Android 13+, this is often a **"Restricted Setting"**. The module includes a guidance dialog explaining how to unblock this setting in the "App Info" menu if the OS disables the toggle.

### 2. Foreground Service & Notifications (`POST_NOTIFICATIONS`)
* **Requirement:** Android 13 (API 33+) requires explicit permission to post notifications.
* **Behavior:** The module requests this on launch. If denied, the Foreground Service will still run, but the system may treat it as a background process and kill it faster. **Always grant this.**

### 3. Battery Exemptions (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)
* **Requirement:** Critical for Samsung and Pixel devices.
* **Behavior:** The app explicitly requests to be added to the "Unrestricted" battery list. This prevents the OS from killing the overlay when the screen is off or the app is idle.

---

## 📱 OEM Considerations (Samsung, Xiaomi, etc.)

Standard Android permissions are not enough for many manufacturers. This module implements specific fixes:

| Manufacturer | Challenge | Solution Implemented |
| :--- | :--- | :--- |
| **Samsung (OneUI)** | Puts apps to "Sleep" aggressively. | `requestBatteryExemption()` forces the app into the "Unrestricted" whitelist. |
| **Xiaomi (MIUI)** | "Auto-Start" is disabled by default. | The module includes `AutoStartPermissionHelper` logic to prompt the user to enable Auto-Start on first run. |
| **Pixel (Stock)** | "Restricted Settings" blocks Overlay permission. | A custom dialog guides the user to "Allow Restricted Settings" in the 3-dot menu. |

---

## 🛠️ Integration Instructions

To use this module in your own application:

### Step 1: Copy Files
Copy the package `com.protocol.overlaylibrary` into your project source code. Ensure you include:
* `OverlayManager.kt`
* `OverlayService.kt`
* `res/layout/overlay_view.xml`

### Step 2: Update Manifest
Add these permissions to your `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE"/>
<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
<uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"/>

<application>
    <service 
        android:name=".OverlayService"
        android:enabled="true"
        android:exported="false"
        android:foregroundServiceType="specialUse" />
</application>
