package com.familyguard.child

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.familyguard.localstore.FirebaseFirestore

/** Feature 7: Notification sync - requires user to grant Notification Access manually. */
class NotificationSyncService : NotificationListenerService() {
    private val db by lazy { FirebaseFirestore.getInstance() }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val deviceId = currentDeviceId() ?: return
        val notif = sbn?.notification ?: return
        val extras = notif.extras

        db.collection("devices").document(deviceId).collection("notifications").add(
            mapOf(
                "app" to sbn.packageName,
                "title" to extras.getString("android.title"),
                "text" to extras.getString("android.text"),
                "timestamp" to sbn.postTime
            )
        )
    }

    private fun currentDeviceId(): String? = null // wire up from stored device ID
}

/** Feature 8: Contact list sync - requires READ_CONTACTS permission. */
class ContactSyncer(private val context: Context, private val deviceId: String) {
    private val db = FirebaseFirestore.getInstance()

    fun syncContacts() {
        val resolver = context.contentResolver
        val cursor = resolver.query(
            android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            null, null, null, null
        ) ?: return

        val contacts = mutableListOf<Map<String, String>>()
        cursor.use {
            while (it.moveToNext()) {
                val nameIdx = it.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = it.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (nameIdx >= 0 && numberIdx >= 0) {
                    contacts.add(mapOf("name" to it.getString(nameIdx), "number" to it.getString(numberIdx)))
                }
            }
        }
        db.collection("devices").document(deviceId).update("contacts", contacts)
    }
}

/** Feature 6: Installed apps list. */
class InstalledAppsReporter(private val context: Context, private val deviceId: String) {
    private val db = FirebaseFirestore.getInstance()

    fun syncInstalledApps() {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(0).map {
            mapOf("packageName" to it.packageName, "label" to pm.getApplicationLabel(it).toString())
        }
        db.collection("devices").document(deviceId).update("installedApps", apps)
    }
}

/** Feature 9: Battery level reporting. */
class BatteryReporter(private val context: Context, private val deviceId: String) {
    private val db = FirebaseFirestore.getInstance()

    fun reportBatteryLevel() {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        db.collection("devices").document(deviceId).update("batteryLevel", level)

        if (level <= 15) {
            db.collection("devices").document(deviceId).collection("alerts").add(
                mapOf("type" to "low_battery", "level" to level, "timestamp" to System.currentTimeMillis())
            )
        }
    }
}

/** Feature 25: Device tampering alert - detects when monitoring permissions get revoked. */
class TamperDetector(private val context: Context, private val deviceId: String) {
    private val db = FirebaseFirestore.getInstance()

    fun checkPermissions(requiredGranted: Boolean, permissionName: String) {
        if (!requiredGranted) {
            db.collection("devices").document(deviceId).collection("alerts").add(
                mapOf(
                    "type" to "tamper",
                    "permission" to permissionName,
                    "timestamp" to System.currentTimeMillis()
                )
            )
        }
    }
}

/** Feature 10: "Request more time" - child-initiated request the parent approves/denies. */
class ExtraTimeRequester(private val deviceId: String) {
    private val db = FirebaseFirestore.getInstance()

    fun requestExtraMinutes(packageName: String, minutes: Int) {
        db.collection("devices").document(deviceId).collection("timeRequests").add(
            mapOf(
                "package" to packageName,
                "minutesRequested" to minutes,
                "status" to "pending",
                "requestedAt" to System.currentTimeMillis()
            )
        )
    }
}
