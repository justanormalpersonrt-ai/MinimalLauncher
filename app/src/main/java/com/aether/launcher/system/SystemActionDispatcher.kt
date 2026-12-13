package com.aether.launcher.system

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

class SystemActionDispatcher(private val context: Context) {

    fun openNotificationPanel() {
        try {
            val intent = Intent("android.intent.action.NOTIFICATION_PANEL")
            context.sendBroadcast(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, "Swipe from top status bar to expand notifications", Toast.LENGTH_SHORT).show()
        }
    }

    fun openQuickSettings() {
        try {
            val intent = Intent(Settings.ACTION_QUICK_SETTINGS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            openNotificationPanel()
        }
    }

    fun triggerLockScreen() {
        val service = AetherGestureAccessibilityService.instance
        if (service != null && service.lockScreenNow()) {
            return
        }
        Toast.makeText(
            context,
            "Enable Aether Gesture Service in Accessibility Settings for non-root screen lock",
            Toast.LENGTH_LONG
        ).show()
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun launchIntentSafely(intent: Intent, options: ActivityOptions? = null) {
        try {
            val finalIntent = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (options != null) {
                context.startActivity(finalIntent, options.toBundle())
            } else {
                context.startActivity(finalIntent)
            }
        } catch (_: Throwable) {
            Toast.makeText(context, "Unable to launch target", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchShortcutUri(uriString: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, "Invalid shortcut URI", Toast.LENGTH_SHORT).show()
        }
    }
}
