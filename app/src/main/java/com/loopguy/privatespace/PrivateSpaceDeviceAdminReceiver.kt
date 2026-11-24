package com.loopguy.privatespace

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Device/profile owner callback. Android keeps a newly provisioned managed profile
 * hidden until its profile owner explicitly enables it.
 */
class PrivateSpaceDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val admin = ComponentName(context, PrivateSpaceDeviceAdminReceiver::class.java)

        if (!dpm.isProfileOwnerApp(context.packageName)) {
            Log.w(TAG, "Provisioning callback received without profile-owner status")
            return
        }

        runCatching {
            dpm.setProfileEnabled(admin)
        }.onFailure { error ->
            Log.e(TAG, "Unable to enable the newly provisioned managed profile", error)
        }
    }

    private companion object {
        const val TAG = "PrivateSpaceDpc"
    }
}
