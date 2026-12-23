package com.familyguard.parent.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.familyguard.localstore.FirebaseAuth
import com.familyguard.localstore.FirebaseFirestore
import kotlin.random.Random

class PairingActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(android.R.layout.simple_list_item_1)
        signInAnonymouslyIfNeeded()
    }

    private fun signInAnonymouslyIfNeeded() {
        if (auth.currentUser == null) {
            auth.signInAnonymously().addOnSuccessListener {
                generatePairingCode()
            }
        } else {
            generatePairingCode()
        }
    }

    /** Creates a 6-digit code the child app enters to link to this parent account. */
    private fun generatePairingCode() {
        val uid = auth.currentUser?.uid ?: return
        val code = Random.nextInt(100000, 999999).toString()

        db.collection("pairingCodes").document(code)
            .set(mapOf(
                "parentUid" to uid,
                "createdAt" to System.currentTimeMillis(),
                "used" to false
            ))
        // Display `code` to the parent in the UI (layout omitted here for brevity).
    }
}
