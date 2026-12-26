package com.kraftonjunlge5zz.randomfitness

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object WorkoutNotifier {
    private const val CHANNEL_ID = "workout"
    private const val NOTIFICATION_ID = 1

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "운동 알림",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { enableVibration(true) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** 앱 전체 알림과 운동 알림 채널이 모두 켜져 있는지. */
    fun canNotify(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        val channel = manager.getNotificationChannel(CHANNEL_ID)
        return manager.areNotificationsEnabled() &&
            channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** 이전 운동 알림은 새 알림으로 바뀌고, 소리와 진동은 매번 다시 울린다. */
    @SuppressLint("MissingPermission") // canNotify()가 알림 권한까지 확인한다.
    fun show(context: Context, exercise: String) {
        createChannel(context)
        if (!canNotify(context)) return
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_dumbbell)
            .setContentTitle(exercise)
            .setContentText("지금 할 운동이에요!")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
