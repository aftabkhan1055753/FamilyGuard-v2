package com.familyguard.child.safety

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import com.google.android.gms.location.LocationServices
import com.familyguard.localstore.FirebaseFirestore

class SosAndLockManager(
    private val context: Context,
    private val deviceId: String,
    private val adminComponent: ComponentName
) {
    private val db = FirebaseFirestore.getInstance()

    /** Call from a dedicated SOS button in the child app's UI. */
    @Suppress("MissingPermission")
    fun triggerSos() {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            db.collection("devices").document(deviceId).collection("alerts").add(
                mapOf(
                    "type" to "sos",
                    "lat" to loc?.latitude,
                    "lng" to loc?.longitude,
                    "timestamp" to System.currentTimeMillis()
                )
            )
        }
    }

    /** Requires the app to be an active Device Admin (user must approve this manually in Settings). */
    fun lockDeviceNow() {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (dpm.isAdminActive(adminComponent)) {
            dpm.lockNow()
        }
    }

    /** Listens for a parent-issued remote lock command and executes it. */
    fun listenForLockCommands() {
        db.collection("devices").document(deviceId).collection("lockCommands")
            .whereEqualTo("executed", false)
            .addSnapshotListener { snapshots, _ ->
                snapshots?.documentChanges?.forEach { change ->
                    lockDeviceNow()
                    change.document.reference.update("executed", true)
                }
            }
    }
}
