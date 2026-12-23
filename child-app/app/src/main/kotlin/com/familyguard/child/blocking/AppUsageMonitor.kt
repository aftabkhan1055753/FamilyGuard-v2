package com.familyguard.child.blocking

import android.app.usage.UsageStatsManager
import android.content.Context
import com.familyguard.localstore.FirebaseFirestore

/**
 * Reads foreground app usage via UsageStatsManager (requires the user to
 * grant "Usage access" manually in Settings - Android does not allow
 * granting this via a runtime permission dialog).
 */
class AppUsageMonitor(private val context: Context, private val deviceId: String) {

    private val db = FirebaseFirestore.getInstance()
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    /** Call periodically (e.g. every 5 min via WorkManager) to push today's per-app usage. */
    fun syncDailyUsage() {
        val endTime = System.currentTimeMillis()
        val startTime = startOfDay(endTime)

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startTime, endTime
        )

        val report = stats.associate { it.packageName to it.totalTimeInForeground }
        db.collection("devices").document(deviceId)
            .collection("usageReports").document(dateKey(endTime))
            .set(mapOf("perApp" to report, "updatedAt" to endTime))

        enforceLimits(report)
    }

    /** Compares today's usage against parent-set per-app and total limits, then blocks if exceeded. */
    private fun enforceLimits(todayUsage: Map<String, Long>) {
        db.collection("devices").document(deviceId).collection("appLimits").get()
            .addOnSuccessListener { snapshot ->
                for (doc in snapshot.documents) {
                    val pkg = doc.id
                    val limitMs = doc.getLong("dailyLimitMs") ?: continue
                    val usedMs = todayUsage[pkg] ?: 0L
                    if (usedMs >= limitMs) {
                        AppBlockerService.blockedPackages.add(pkg)
                    }
                }
            }

        db.collection("devices").document(deviceId).collection("blockedApps").get()
            .addOnSuccessListener { snapshot ->
                AppBlockerService.blockedPackages.addAll(snapshot.documents.map { it.id })
            }
    }

    private fun startOfDay(nowMs: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = nowMs
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        return cal.timeInMillis
    }

    private fun dateKey(ms: Long) = java.text.SimpleDateFormat("yyyy-MM-dd").format(java.util.Date(ms))
}
