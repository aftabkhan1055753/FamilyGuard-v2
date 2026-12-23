package com.familyguard.child.sms

import android.content.ContentValues
import android.content.Context
import android.provider.Telephony

object SmsStorageHelper {
    fun insertIncoming(context: Context, sender: String, body: String) {
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, sender)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
        }
        context.contentResolver.insert(Telephony.Sms.CONTENT_URI, values)
    }
}
