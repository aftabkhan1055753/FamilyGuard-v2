package com.familyguard.child.filtering

import android.content.Intent
import android.net.VpnService
import com.familyguard.localstore.FirebaseFirestore

/**
 * Device-wide web filtering on non-rooted Android realistically requires
 * a local VPN (VpnService) that routes DNS through this process so blocked
 * domains/categories can be dropped before resolution. This file sketches
 * the service shell; actual packet parsing (DNS message decode, category
 * list matching) needs a dedicated library (e.g. a minimal DNS parser) and
 * is not trivial - budget real time for this piece specifically.
 */
class WebFilterVpnService : VpnService() {

    private val db = FirebaseFirestore.getInstance()
    private var blockedDomains: Set<String> = emptySet()
    private var blockedCategories: Set<String> = emptySet()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        loadFilterLists()
        startVpnTunnel()
        return START_STICKY
    }

    private fun loadFilterLists() {
        val deviceId = intent_deviceId() ?: return
        db.collection("devices").document(deviceId).collection("webFilter")
            .document("config").get()
            .addOnSuccessListener { doc ->
                blockedDomains = (doc.get("domains") as? List<String>)?.toSet() ?: emptySet()
                blockedCategories = (doc.get("categories") as? List<String>)?.toSet() ?: emptySet()
            }
    }

    private fun startVpnTunnel() {
        val builder = Builder()
            .addAddress("10.0.0.2", 32)
            .addDnsServer("8.8.8.8")
            .addRoute("0.0.0.0", 0)
            .setSession("FamilyGuard Filter")

        val vpnInterface = builder.establish() ?: return
        // A background thread should read from vpnInterface's FileDescriptor,
        // parse outgoing DNS queries, drop/redirect ones matching
        // blockedDomains/blockedCategories, and write allowed traffic onward.
        // Omitted here: needs a DNS parsing dependency and careful threading.
    }

    private fun intent_deviceId(): String? = null // wire up from a stored device ID at app install time

    override fun onDestroy() {
        super.onDestroy()
    }
}
