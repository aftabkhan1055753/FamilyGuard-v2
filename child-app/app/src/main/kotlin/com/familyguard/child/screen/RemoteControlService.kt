package com.familyguard.child.screen

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.familyguard.localstore.FirebaseFirestore

/**
 * Separate Accessibility Service (or merge with AppBlockerService's
 * android:canPerformGestures flag) that listens for tap/swipe commands
 * sent by the parent during an active screen mirroring session and
 * replays them as real touch gestures.
 */
class RemoteControlService : AccessibilityService() {

    private val db = FirebaseFirestore.getInstance()

    override fun onServiceConnected() {
        super.onServiceConnected()
        listenForGestureCommands()
    }

    private fun listenForGestureCommands() {
        val deviceId = currentDeviceId() ?: return
        db.collection("devices").document(deviceId).collection("remoteGestures")
            .whereEqualTo("executed", false)
            .addSnapshotListener { snapshots, _ ->
                snapshots?.documentChanges?.forEach { change ->
                    val doc = change.document
                    val x = doc.getDouble("x")?.toFloat() ?: return@forEach
                    val y = doc.getDouble("y")?.toFloat() ?: return@forEach
                    val type = doc.getString("type") ?: "tap"

                    when (type) {
                        "tap" -> dispatchTap(x, y)
                        "swipe" -> {
                            val x2 = doc.getDouble("x2")?.toFloat() ?: x
                            val y2 = doc.getDouble("y2")?.toFloat() ?: y
                            dispatchSwipe(x, y, x2, y2)
                        }
                    }
                    doc.reference.update("executed", true)
                }
            }
    }

    private fun dispatchTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        dispatchGesture(gesture, null, null)
    }

    private fun dispatchSwipe(x1: Float, y1: Float, x2: Float, y2: Float) {
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        dispatchGesture(gesture, null, null)
    }

    private fun currentDeviceId(): String? = null // wire up from stored device ID at app install time

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
