package com.familyguard.parent.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.familyguard.localstore.FirebaseAuth
import com.familyguard.localstore.FirebaseFirestore

/** Feature 32: Family Locator - plots every paired child device's lastLocation on one map. */
class FamilyMapActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(android.R.layout.simple_list_item_1)

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        db.collection("devices").whereEqualTo("parentUid", uid)
            .addSnapshotListener { snapshots, _ ->
                val markers = snapshots?.documents?.mapNotNull { doc ->
                    val loc = doc.get("lastLocation") as? Map<*, *> ?: return@mapNotNull null
                    Triple(doc.getString("childName") ?: "Device", loc["lat"] as? Double, loc["lng"] as? Double)
                }
                // Bind `markers` to a map view (Google Maps SDK or any MapLibre-based
                // free alternative, since Google Maps requires a billing-enabled key).
            }
    }
}
