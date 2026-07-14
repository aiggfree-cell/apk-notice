package com.example

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.AppDatabase
import com.example.data.TriggerHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d("NotificationListener", "Notification Listener Connected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val packageName = sbn.packageName
        val extras = sbn.notification?.extras ?: return
        
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        Log.d("NotificationListener", "Notification caught from package: $packageName, title: $title, text: $text")

        // Avoid self-triggering or triggering when an alarm is already firing
        if (packageName == this.packageName) {
            Log.d("NotificationListener", "Skipping self-notification")
            return
        }

        if (AlarmService.isFiring.value) {
            Log.d("NotificationListener", "Alarm is already actively firing. Skipping trigger.")
            return
        }

        serviceScope.launch {
            try {
                val database = AppDatabase.getDatabase(applicationContext)
                val dao = database.triggerDao()
                
                val trigger = dao.getTriggerByPackage(packageName)
                if (trigger != null && trigger.isEnabled) {
                    val keyword = trigger.keyword.trim()
                    val matchesKeyword = if (keyword.isEmpty()) {
                        true
                    } else {
                        title.contains(keyword, ignoreCase = true) || text.contains(keyword, ignoreCase = true)
                    }

                    if (matchesKeyword) {
                        Log.d("NotificationListener", "MATCH FOUND! Triggering alarm for ${trigger.appName}")
                        
                        // 1. Log trigger to history
                        val history = TriggerHistory(
                            packageName = packageName,
                            appName = trigger.appName,
                            notiTitle = title,
                            notiText = text
                        )
                        dao.insertHistory(history)

                        // 2. Start alarm
                        AlarmService.startAlarm(
                            context = applicationContext,
                            appName = trigger.appName,
                            packageName = packageName,
                            title = title,
                            text = text,
                            playSound = trigger.playSound,
                            vibrate = trigger.vibrate,
                            ringtoneUri = trigger.ringtoneUri
                        )
                    } else {
                        Log.d("NotificationListener", "Trigger found but keyword '$keyword' not matched in content.")
                    }
                }
            } catch (e: Exception) {
                Log.e("NotificationListener", "Error processing incoming notification", e)
            }
        }
    }
}
