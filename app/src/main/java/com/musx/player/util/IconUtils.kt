package com.musx.player.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.musx.player.data.model.AppIconType

/**
 * Switches the active launcher `<activity-alias>` via [PackageManager].
 */
object IconUtils {
    fun setIcon(context: Context, iconType: AppIconType) {
        val pm = context.packageManager

        // Enable the newly selected alias before disabling the rest so the
        // package always has an active LAUNCHER entry.
        val ordered = listOf(iconType) + AppIconType.entries.filter { it != iconType }
        for (option in ordered) {
            val component = ComponentName(context, option.aliasClassName)
            val desiredState = if (option == iconType) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            try {
                if (pm.getComponentEnabledSetting(component) != desiredState) {
                    pm.setComponentEnabledSetting(
                        component,
                        desiredState,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            } catch (_: Exception) {
            }
        }
    }
}
