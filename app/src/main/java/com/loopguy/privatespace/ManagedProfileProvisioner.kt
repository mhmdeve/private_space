package com.loopguy.privatespace

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

internal class ManagedProfileProvisioner(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val devicePolicyManager =
        appContext.getSystemService(DevicePolicyManager::class.java)

    fun checkReadiness(): ProvisioningState {
        val supported =
            packageManager.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)
        if (!supported) {
            return ProvisioningReadiness.evaluate(false, false, false)
        }

        val intent = createProvisioningIntent()
        val handlerAvailable = intent.resolveActivity(packageManager) != null
        val allowed = runCatching {
            devicePolicyManager.isProvisioningAllowed(
                DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE
            )
        }.getOrDefault(false)

        return ProvisioningReadiness.evaluate(supported, allowed, handlerAvailable)
    }

    fun createProvisioningIntent(): Intent {
        val admin = ComponentName(appContext, PrivateSpaceDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                admin.flattenToString()
            )
        }
    }
}
