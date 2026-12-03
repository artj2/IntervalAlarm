package com.example.intervalalarm

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.example.intervalalarm.alarm.AlarmScheduler
import com.example.intervalalarm.data.AlarmPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.File

class IntervalAlarmApp : Application() {

    companion object {
        const val CHANNEL_ALARM = "interval_alarm_channel"
        const val CHANNEL_SERVICE = "alarm_service_channel"
        const val CHANNEL_TIMER = "timer_service_channel"
        const val CHANNEL_TIMER_ALERTS = "timer_alerts_channel"
    }

    override fun onCreate() {
        super.onCreate()
        sanitizeRestoredStateIfNeeded()
        val nm = getSystemService(NotificationManager::class.java)

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALARM,
                getString(R.string.channel_alarm_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SERVICE,
                getString(R.string.channel_service_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_TIMER,
                getString(R.string.channel_timer_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_TIMER_ALERTS,
                getString(R.string.channel_timer_alerts_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300)
            }
        )
    }

    private fun sanitizeRestoredStateIfNeeded() {
        val sentinel = File(noBackupFilesDir, ".install_initialized")
        if (sentinel.exists()) return

        val prefsFile = File(filesDir, "datastore/alarm_prefs.preferences_pb")
        try {
            if (prefsFile.exists()) {
                runBlocking(Dispatchers.IO) {
                    AlarmPreferences.sanitizeTransientState(
                        ctx = this@IntervalAlarmApp,
                        clearScheduleState = !AlarmScheduler.hasPendingAlarm(this@IntervalAlarmApp)
                    )
                }
            }
            sentinel.parentFile?.mkdirs()
            sentinel.createNewFile()
        } catch (e: Exception) {
            android.util.Log.w("IntervalAlarmApp", "Failed to sanitize restored state", e)
        }
    }
}
