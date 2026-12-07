package com.example.admin.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.admin.MainActivity
import com.example.admin.R
import com.example.admin.webview.AdminWebConfig

object AdminNotificationManager {
    const val CHANNEL_ADMIN_ORDERS = "shikorr_admin_orders"
    const val CHANNEL_ADMIN_SYSTEM = "shikorr_admin_system"
    const val EXTRA_TARGET_URL = "extra_admin_target_url"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val ordersChannel = NotificationChannel(
            CHANNEL_ADMIN_ORDERS,
            context.getString(R.string.channel_admin_orders_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_admin_orders_description)
            enableVibration(true)
        }

        val systemChannel = NotificationChannel(
            CHANNEL_ADMIN_SYSTEM,
            context.getString(R.string.channel_admin_system_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.channel_admin_system_description)
        }

        manager.createNotificationChannels(listOf(ordersChannel, systemChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showTestAdminAlert(context: Context, targetUrl: String) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_URL, targetUrl)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ADMIN_ORDERS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(context.getString(R.string.test_notification_title))
            .setContentText(context.getString(R.string.test_notification_body))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(context.getString(R.string.test_notification_body)),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.notify(1001, notification)
    }

    fun extractTargetUrl(intent: Intent?): String? {
        if (intent == null) return null
        val target = intent.getStringExtra(EXTRA_TARGET_URL)
        return AdminWebConfig.normalizeTrustedAdminUrl(target)
    }
}

/**
 * Extension point for wiring Firebase Cloud Messaging (FCM) to Laravel admin order webhooks.
 */
interface AdminPushGateway {
    fun onNewAdminDeviceToken(token: String)
    fun onOrderAlertReceived(title: String?, body: String?, targetUrl: String?)
}
