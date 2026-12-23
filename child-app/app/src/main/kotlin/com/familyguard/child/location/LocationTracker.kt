package com.familyguard.child.location

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.*
import com.familyguard.localstore.FirebaseFirestore

/** Reports periodic location + evaluates configured geofences client-side. */
class LocationTracker(
    private val context: Context,
    private val deviceId: String
) {
    private val db = FirebaseFirestore.getInstance()
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private var callback: LocationCallback? = null

    @SuppressLint("MissingPermission")
    fun start(intervalMs: Long = 60_000L) {
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, intervalMs).build()

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                uploadLocation(loc.latitude, loc.longitude)
                checkGeofences(loc.latitude, loc.longitude)
            }
        }
        fusedClient.requestLocationUpdates(request, callback!!, Looper.getMainLooper())
    }

    fun stop() {
        callback?.let { fusedClient.removeLocationUpdates(it) }
    }

    private fun uploadLocation(lat: Double, lng: Double) {
        db.collection("devices").document(deviceId)
            .collection("locationHistory").document(System.currentTimeMillis().toString())
            .set(mapOf("lat" to lat, "lng" to lng, "timestamp" to System.currentTimeMillis()))

        db.collection("devices").document(deviceId)
            .update("lastLocation", mapOf("lat" to lat, "lng" to lng, "timestamp" to System.currentTimeMillis()))
    }

    /** Parent-defined safe zones are read once and cached; a full implementation would listen for changes. */
    private fun checkGeofences(lat: Double, lng: Double) {
        db.collection("devices").document(deviceId).collection("geofences").get()
            .addOnSuccessListener { snapshot ->
                for (doc in snapshot.documents) {
                    val centerLat = doc.getDouble("lat") ?: continue
                    val centerLng = doc.getDouble("lng") ?: continue
                    val radiusM = doc.getDouble("radiusMeters") ?: continue
                    val name = doc.getString("name") ?: "Zone"

                    val distance = haversineMeters(lat, lng, centerLat, centerLng)
                    val wasInside = doc.getBoolean("childInside") ?: false
                    val isInside = distance <= radiusM

                    if (isInside != wasInside) {
                        doc.reference.update("childInside", isInside)
                        db.collection("devices").document(deviceId).collection("alerts")
                            .add(mapOf(
                                "type" to "geofence",
                                "zone" to name,
                                "event" to if (isInside) "entered" else "exited",
                                "timestamp" to System.currentTimeMillis()
                            ))
                    }
                }
            }
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2).let { it * it } +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2).let { it * it }
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }
}
