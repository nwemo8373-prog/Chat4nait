package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object VeraNotificationHelper {
    const val CHANNEL_MESSAGES = "vera_messages"
    const val CHANNEL_SOCIAL = "vera_social"
    const val CHANNEL_SECURITY = "vera_security"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_MESSAGES,
                "رسائل VERA NEGM",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "إشعارات الرسائل الجديدة والمحادثات الفورية"
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_SOCIAL,
                "التفاعل وطلبات الصداقة",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "تنبيهات المتابعة وطلبات الإضافة والتفاعلات"
            },
            NotificationChannel(
                CHANNEL_SECURITY,
                "الأمان والدخول",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "تنبيهات تسجيل الدخول والأجهزة المرتبطة"
                enableVibration(true)
            },
        )
        nm.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        hidePreview: Boolean = false,
        quietHours: Boolean = false,
    ): Boolean {
        if (quietHours) return false
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        return try {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val contentText = if (hidePreview) "لديك إشعار جديد (المحتوى مخفي للخصوصية)" else body
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_vn_bubble_logo)
                .setContentTitle(title)
                .setContentText(contentText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (e: SecurityException) {
            Log.w("VeraNotifications", "Notification permission denied: ${e.message}")
            false
        } catch (e: Exception) {
            Log.w("VeraNotifications", "Failed to show notification: ${e.message}")
            false
        }
    }

    fun showTestNotification(context: Context, isAr: Boolean): Boolean {
        return showNotification(
            context = context,
            channelId = CHANNEL_MESSAGES,
            notificationId = 9001,
            title = if (isAr) "VERA NEGM • إشعار نشط" else "VERA NEGM • Notifications Active",
            body = if (isAr) "نظام الإشعارات يعمل بنجاح 100% على جهازك." else "Notifications are working 100% on your device.",
            hidePreview = false,
            quietHours = false,
        )
    }
}
