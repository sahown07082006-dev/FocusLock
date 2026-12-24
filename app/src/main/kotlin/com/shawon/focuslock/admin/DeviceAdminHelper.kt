package com.shawon.focuslock.admin

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent

object DeviceAdminHelper {

    fun isAdminActive(context: Context): Boolean {
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                ?: return false
            dpm.isAdminActive(FocusDeviceAdminReceiver.componentName(context))
        } catch (_: Exception) {
            false
        }
    }

    fun lockDeviceNowIfActive(context: Context): Boolean {
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                ?: return false
            val component = FocusDeviceAdminReceiver.componentName(context)
            if (!dpm.isAdminActive(component)) return false
            dpm.lockNow()
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun requestActivation(context: Context): Boolean {
        return try {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(
                    DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                    FocusDeviceAdminReceiver.componentName(context),
                )
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Prevents accidental uninstall and locks the screen when tamper pages open during Strict Mode or Uninstall Lock.",
                )
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val resolved = intent.resolveActivity(context.packageManager) ?: return false
            intent.component = resolved
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun deactivate(context: Context) {
        try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                ?: return
            val component = FocusDeviceAdminReceiver.componentName(context)
            if (dpm.isAdminActive(component)) {
                dpm.removeActiveAdmin(component)
            }
        } catch (_: Exception) {
            // Safe ignore
        }
    }
}
