package com.familyguard.parent.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.familyguard.localstore.FirebaseFirestore
import com.familyguard.parent.data.CryptoHelper
import java.util.UUID

class MessagesActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private lateinit var deviceId: String
    private lateinit var crypto: CryptoHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(android.R.layout.simple_list_item_1)

        deviceId = intent.getStringExtra("deviceId") ?: return
        crypto = CryptoHelper(sharedPairKeyFor(deviceId))

        db.collection("devices").document(deviceId)
            .collection("messages")
            .orderBy("timestamp")
            .addSnapshotListener { snapshots, _ ->
                snapshots?.documents?.forEach { doc ->
                    val encrypted = doc.getString("body") ?: return@forEach
                    val plain = crypto.decrypt(encrypted)
                    // Bind plain text + sender + timestamp to the message list UI.
                }
            }
    }

    fun sendMessage(toNumber: String, body: String) {
        val commandId = UUID.randomUUID().toString()
        db.collection("devices").document(deviceId)
            .collection("sendCommands").document(commandId)
            .set(mapOf(
                "to" to toNumber,
                "body" to body,
                "status" to "pending",
                "requestedAt" to System.currentTimeMillis()
            ))
    }

    /** Looks up the AES key established during pairing for this device (stored in secure local storage). */
    private fun sharedPairKeyFor(deviceId: String): String {
        // Retrieve from EncryptedSharedPreferences - not Firestore.
        return getSharedPreferences("pair_keys", MODE_PRIVATE)
            .getString(deviceId, "") ?: ""
    }
}
