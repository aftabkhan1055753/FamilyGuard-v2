package com.familyguard.child.blocking

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Requires the user to manually enable this as an Accessibility Service
 * (Settings > Accessibility) - Android does not allow silent enabling.
 * Detects which app comes to the foreground and sends the device Home
 * if that package is in the blocked set.
 */
class AppBlockerService : AccessibilityService() {

    companion object {
        /** Populated by AppUsageMonitor from Firestore's blockedApps / exceeded limits. */
        val blockedPackages: MutableSet<String> = mutableSetOf()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg in blockedPackages) {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(homeIntent)
        }
    }

    override fun onInterrupt() {}
}
