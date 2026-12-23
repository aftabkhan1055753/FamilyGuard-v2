package com.familyguard.parent.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.familyguard.localstore.FirebaseAuth
import com.familyguard.localstore.FirebaseFirestore

class DashboardActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(android.R.layout.simple_list_item_1)

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        db.collection("devices")
            .whereEqualTo("parentUid", uid)
            .addSnapshotListener { snapshots, _ ->
                // Bind snapshots?.documents to a RecyclerView showing each
                // child device: name, online status, battery, last location.
            }
    }
}
