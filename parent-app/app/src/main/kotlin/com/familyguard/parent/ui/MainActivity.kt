package com.familyguard.parent.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.familyguard.localstore.FirebaseAuth

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(android.R.layout.simple_list_item_1)

        val user = FirebaseAuth.getInstance().currentUser
        val next = if (user == null) PairingActivity::class.java else DashboardActivity::class.java
        startActivity(Intent(this, next))
        finish()
    }
}
