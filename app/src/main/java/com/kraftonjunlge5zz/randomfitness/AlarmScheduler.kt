package com.kraftonjunlge5zz.randomfitness

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.Instant
import java.time.ZoneId

/** 항상 "다음 알림" 하나만 예약해 두고, 울릴 때마다 그다음 것을 예약한다. */
object AlarmScheduler {
    private const val EXTRA_SCHEDULED_AT = "scheduledAt"

    /** 저장된 설정에 맞춰 [after] 이후의 알림을 다시 예약한다. 예약할 것이 없으면 기존 예약을 취소한다. */
    fun reschedule(context: Context, after: Instant = Instant.now()) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val next = ConfigStore(context).load().nextAlarm(after, ZoneId.systemDefault())
        val at = next?.toEpochMilli() ?: 0L
        // 같은 PendingIntent로 예약하면 이전 예약을 대체한다.
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_SCHEDULED_AT, at),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        when {
            next == null -> alarmManager.cancel(pendingIntent)
            alarmManager.canScheduleExactAlarms() ->
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
            // Android 12에서 사용자가 정확한 알람 권한을 끈 경우: 조금 늦더라도 알림은 보낸다.
            else -> alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
        }
    }

    fun scheduledTime(intent: Intent): Instant =
        Instant.ofEpochMilli(intent.getLongExtra(EXTRA_SCHEDULED_AT, 0L))
}

/** 예약한 시각에 실행된다. 운동을 하나 뽑아 알리고 다음 알림을 예약한다. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // 시계가 살짝 뒤로 보정돼도 같은 알림이 두 번 울리지 않도록 예약 시각 이후로 잡는다.
        AlarmScheduler.reschedule(
            context,
            after = maxOf(Instant.now(), AlarmScheduler.scheduledTime(intent)),
        )
        ConfigStore(context).load().exercises.randomOrNull()?.let {
            WorkoutNotifier.show(context, it)
        }
    }
}

/** 재부팅, 앱 업데이트, 시계·시간대 변경으로 예약이 사라지거나 어긋나면 다시 예약한다. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = AlarmScheduler.reschedule(context)
}
