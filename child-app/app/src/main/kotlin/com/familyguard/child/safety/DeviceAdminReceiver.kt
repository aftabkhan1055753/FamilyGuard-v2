package com.familyguard.child.safety

import android.app.admin.DeviceAdminReceiver as AndroidDeviceAdminReceiver

/** Registered in AndroidManifest.xml; user must explicitly activate it under Settings > Device admin apps. */
class FamilyGuardDeviceAdminReceiver : AndroidDeviceAdminReceiver()
