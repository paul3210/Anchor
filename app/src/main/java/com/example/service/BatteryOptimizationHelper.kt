package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

enum class DeviceManufacturerGroup(
    val title: String,
    val steps: String,
) {
    SAMSUNG(
        title = "Samsung",
        steps = "App info > Battery > Unrestricted & add Anchor to Never sleeping apps",
    ),
    OPPO_REALME_ONEPLUS(
        title = "OPPO / Realme / OnePlus",
        steps = "App info > Battery usage > Allow background activity & Auto-launch",
    ),
    XIAOMI_REDMI(
        title = "Xiaomi / Redmi",
        steps = "Enable Autostart & set Battery saver to No restrictions",
    ),
}

object BatteryOptimizationHelper {

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }

    fun openIgnoreBatteryOptimizations(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val directIntent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching { context.startActivity(directIntent) }.isSuccess
            if (launched) return

            val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallbackIntent) }
        }
    }

    fun detectManufacturerGroup(): DeviceManufacturerGroup? {
        val m = Build.MANUFACTURER.orEmpty().lowercase()
        return when {
            m.contains("samsung") -> DeviceManufacturerGroup.SAMSUNG
            m.contains("oppo") || m.contains("realme") || m.contains("oneplus") ->
                DeviceManufacturerGroup.OPPO_REALME_ONEPLUS
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ->
                DeviceManufacturerGroup.XIAOMI_REDMI
            else -> null
        }
    }
}
