package com.familyguard.child.sms

import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.telephony.SmsManager
import com.familyguard.localstore.FirebaseFirestore
import com.familyguard.child.crypto.CryptoManager

/**
 * Requires the app to be set as the device's default SMS app.
 * Android only grants READ_SMS / SEND_SMS / RECEIVE_SMS at runtime
 * to whichever app the user has chosen as default SMS handler.
 *
 * Child device must show a persistent, non-dismissible notification
 * while this module is active ("Messages are monitored by <parent>").
 */
class SmsSyncManager(
    private val context: Context,
    private val deviceId: String,
    private val crypto: CryptoManager
) {

    private val db = FirebaseFirestore.getInstance()
    private var observer: ContentObserver? = null

    /** Starts watching content://sms for new inbound/outbound messages. */
    fun startObserving() {
        val handler = Handler(Looper.getMainLooper())
        observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                syncLatestMessages()
            }
        }
        context.contentResolver.registerContentObserver(
            Telephony.Sms.CONTENT_URI,
            true,
            observer!!
        )
        // initial sync on start
        syncLatestMessages()
    }

    fun stopObserving() {
        observer?.let { context.contentResolver.unregisterContentObserver(it) }
    }

    /** Reads recent SMS from the system provider and uploads encrypted copies. */
    private fun syncLatestMessages() {
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE // 1 = inbox, 2 = sent
        )

        val cursor = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection,
            null,
            null,
            "${Telephony.Sms.DATE} DESC LIMIT 50"
        ) ?: return

        cursor.use {
            while (it.moveToNext()) {
                val id = it.getString(it.getColumnIndexOrThrow(Telephony.Sms._ID))
                val address = it.getString(it.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)) ?: "unknown"
                val body = it.getString(it.getColumnIndexOrThrow(Telephony.Sms.BODY)) ?: ""
                val date = it.getLong(it.getColumnIndexOrThrow(Telephony.Sms.DATE))
                val type = it.getInt(it.getColumnIndexOrThrow(Telephony.Sms.TYPE))

                val direction = if (type == Telephony.Sms.MESSAGE_TYPE_INBOX) "incoming" else "outgoing"
                val encryptedBody = crypto.encrypt(body)

                val data = hashMapOf(
                    "localId" to id,
                    "sender" to if (direction == "incoming") address else deviceId,
                    "receiver" to if (direction == "outgoing") address else deviceId,
                    "body" to encryptedBody,
                    "timestamp" to date,
                    "direction" to direction
                )

                db.collection("devices").document(deviceId)
                    .collection("messages").document(id)
                    .set(data)
            }
        }
    }

    /** Sends an SMS on behalf of the parent's remote "send" command. */
    fun sendSms(toNumber: String, body: String, commandId: String) {
        try {
            val smsManager = context.getSystemService(SmsManager::class.java)
            smsManager.sendTextMessage(toNumber, null, body, null, null)

            db.collection("devices").document(deviceId)
                .collection("sendCommands").document(commandId)
                .update("status", "sent")
        } catch (e: Exception) {
            db.collection("devices").document(deviceId)
                .collection("sendCommands").document(commandId)
                .update("status", "failed", "error", e.message)
        }
    }

    /** Listens for pending send-commands created by the parent app. */
    fun listenForSendCommands() {
        db.collection("devices").document(deviceId)
            .collection("sendCommands")
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshots, _ ->
                snapshots?.documentChanges?.forEach { change ->
                    val doc = change.document
                    val to = doc.getString("to") ?: return@forEach
                    val body = doc.getString("body") ?: return@forEach
                    sendSms(to, body, doc.id)
                }
            }
    }
}
