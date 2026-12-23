package com.familyguard.child.sms

import android.app.Activity
import android.os.Bundle
import android.telephony.SmsManager

/** Handles smsto: intents so the system treats this app as a valid default SMS app. */
class SmsSendActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val number = intent?.data?.schemeSpecificPart
        val body = intent?.getStringExtra("sms_body")
        if (number != null && body != null) {
            getSystemService(SmsManager::class.java).sendTextMessage(number, null, body, null, null)
        }
        finish()
    }
}
