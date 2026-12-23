package com.familyguard.child

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // TODO: pairing-code UI, consent screen, request permissions
        startForegroundService(Intent(this, MonitoringForegroundService::class.java))
    }
}
