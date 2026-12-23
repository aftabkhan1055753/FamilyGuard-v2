package com.familyguard.child.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Required stub receiver for default-SMS-app eligibility (MMS delivery). */
class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // MMS handling intentionally minimal for v1; extend if MMS sync is needed.
    }
}
