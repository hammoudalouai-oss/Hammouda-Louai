package com.hammoudalouai.coolraybattle.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable?
)

/**
 * Discovers real launchable applications using Play-compliant ACTION_MAIN/CATEGORY_LAUNCHER queries.
 */
class InstalledAppsRepository(private val context: Context) {

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = try {
            pm.queryIntentActivities(intent, 0)
        } catch (_: Exception) {
            emptyList()
        }

        activities
            .filter { it.activityInfo.packageName != context.packageName }
            .map { resolveInfo ->
                val label = resolveInfo.loadLabel(pm)?.toString()?.trim()
                    .orEmpty()
                    .ifEmpty { resolveInfo.activityInfo.packageName }
                val icon = try {
                    resolveInfo.loadIcon(pm)
                } catch (_: Exception) {
                    null
                }
                InstalledAppInfo(
                    label = label,
                    packageName = resolveInfo.activityInfo.packageName,
                    activityName = resolveInfo.activityInfo.name,
                    icon = icon
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Manages Standalone App Mode vs. Optional Default Launcher Mode using standard Android APIs.
 * Never requires privileged permissions or root access; always preserves native Android recovery.
 */
class LauncherModeManager(private val context: Context) {

    private val aliasComponent: ComponentName
        get() = ComponentName(context.packageName, "com.hammoudalouai.coolraybattle.LauncherHomeAlias")

    fun isHomeLauncherAliasEnabled(): Boolean {
        return try {
            val state = context.packageManager.getComponentEnabledSetting(aliasComponent)
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } catch (_: Exception) {
            false
        }
    }

    fun setHomeLauncherAliasEnabled(enabled: Boolean): Boolean {
        return try {
            val newState = if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            context.packageManager.setComponentEnabledSetting(
                aliasComponent,
                newState,
                PackageManager.DONT_KILL_APP
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openAndroidHomeAppChooser(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            openNativeAndroidSettings()
        }
    }

    fun openNativeAndroidSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
