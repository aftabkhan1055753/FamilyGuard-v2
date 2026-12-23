package com.familyguard.child.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/**
 * Required receiver for default-SMS-app status. Android delivers
 * incoming SMS here instead of to the system inbox app when this
 * app is selected as default.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_DELIVER_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (msg in messages) {
                val sender = msg.originatingAddress ?: "unknown"
                val body = msg.messageBody ?: ""
                // Persist to system SMS provider, then the ContentObserver
                // in SmsSyncManager picks it up and syncs to Firestore.
                SmsStorageHelper.insertIncoming(context, sender, body)
            }
        }
    }
}
