package com.shawon.focuslock.blocking

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

object AccessibilityAutoHeal {

    fun isPermitted(context: Context): Boolean {
        return try {
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
                PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            false
        }
    }

    fun ensureEnabledIfPermitted(context: Context): Boolean {
        if (!isPermitted(context)) return false
        return try {
            val cr = context.contentResolver
            val component = ComponentName(context, FocusAccessibilityService::class.java)
            val flat = component.flattenToString()
            val shortFlat = component.flattenToShortString()

            val current = Settings.Secure.getString(
                cr,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()

            val alreadyListed = current.split(':')
                .any { it.equals(flat, ignoreCase = true) || it.equals(shortFlat, ignoreCase = true) }

            if (!alreadyListed) {
                val updated = if (current.isBlank()) flat else "$current:$flat"
                Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, updated)
            }
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            true
        } catch (_: Exception) {
            false
        }
    }
}
