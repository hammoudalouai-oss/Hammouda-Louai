package com.hammoudalouai.coolraybattle.core.cockpit

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hammoudalouai.coolraybattle.R

/**
 * Legitimate, permission-aware Android notification publisher for COOLRAY BATTLE maintenance
 * reminders, routine executions, and diagnostic alerts. Never fabricates alerts.
 */
class BattleNotificationsHelper(private val context: Context) {

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Coolray Battle Maintenance & Routines",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Owner maintenance reminders, routine execution summaries, and diagnostic notifications."
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    fun postNotification(id: Int, title: String, body: String): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannel()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_coolray_battle_fg)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        return runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        }.getOrDefault(false)
    }

    companion object {
        const val CHANNEL_ID = "coolray_battle_alerts"
    }
}
