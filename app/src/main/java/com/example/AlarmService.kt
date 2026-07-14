package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.d("AlarmService", "AlarmService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        Log.d("AlarmService", "AlarmService start command with action: $action")

        if (action == ACTION_STOP) {
            stopAlarmInternal()
            stopSelf()
            return START_NOT_STICKY
        }

        val appName = intent?.getStringExtra(EXTRA_APP_NAME) ?: "Unknown App"
        val packageName = intent?.getStringExtra(EXTRA_PACKAGE_NAME) ?: ""
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: ""
        val text = intent?.getStringExtra(EXTRA_TEXT) ?: ""
        val ringtoneUriStr = intent?.getStringExtra(EXTRA_RINGTONE_URI) ?: ""
        val shouldPlaySound = intent?.getBooleanExtra(EXTRA_PLAY_SOUND, true) ?: true
        val shouldVibrate = intent?.getBooleanExtra(EXTRA_VIBRATE, true) ?: true

        _isFiring.value = true
        _firingTriggerAppName.value = appName
        _firingTriggerPackageName.value = packageName
        _firingTriggerTitle.value = title
        _firingTriggerText.value = text

        // Show a high priority notification to let user dismiss easily even if app is closed
        showAlarmNotification(appName, text)

        if (shouldPlaySound) {
            startSound(ringtoneUriStr)
        }

        if (shouldVibrate) {
            startVibration()
        }

        return START_NOT_STICKY
    }

    private fun startSound(ringtoneUriStr: String) {
        try {
            mediaPlayer?.release()
            
            val uri = if (ringtoneUriStr.isEmpty()) {
                android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                    ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
            } else {
                Uri.parse(ringtoneUriStr)
            }

            mediaPlayer = MediaPlayer().apply {
                setDataSource(this@AlarmService, uri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e("AlarmService", "Failed to play alarm sound", e)
            // Fallback beep using tone generator or simple resource could be here, but standard is fine
        }
    }

    private fun startVibration() {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            val pattern = longArrayOf(0, 800, 800) // Vibrate 800ms, pause 800ms
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.e("AlarmService", "Failed to start vibration", e)
        }
    }

    private fun showAlarmNotification(appName: String, text: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "alarm_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Notification Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Channel for active app notification triggered alarms"
                setSound(null, null) // Play sound inside service instead for better control
                enableVibration(false) // Vibrate inside service instead
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Open MainActivity when clicked
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Direct stop pending intent
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AlarmService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("BÁO ĐỘNG: $appName")
            .setContentText(if (text.isEmpty()) "Phát hiện thông báo mới!" else text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(contentIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "TẮT CHUÔNG (DISMISS)", stopIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun stopAlarmInternal() {
        Log.d("AlarmService", "Stopping alarm sound and vibration")
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            Log.e("AlarmService", "Error stopping MediaPlayer", e)
        }

        try {
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            Log.e("AlarmService", "Error cancelling Vibrator", e)
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)

        _isFiring.value = false
        _firingTriggerAppName.value = ""
        _firingTriggerPackageName.value = ""
        _firingTriggerTitle.value = ""
        _firingTriggerText.value = ""
    }

    override fun onDestroy() {
        stopAlarmInternal()
        super.onDestroy()
        Log.d("AlarmService", "AlarmService destroyed")
    }

    companion object {
        private const val NOTIFICATION_ID = 9999
        private const val ACTION_STOP = "com.example.ACTION_STOP"
        private const val EXTRA_APP_NAME = "extra_app_name"
        private const val EXTRA_PACKAGE_NAME = "extra_package_name"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_TEXT = "extra_text"
        private const val EXTRA_PLAY_SOUND = "extra_play_sound"
        private const val EXTRA_VIBRATE = "extra_vibrate"
        private const val EXTRA_RINGTONE_URI = "extra_ringtone_uri"

        private val _isFiring = MutableStateFlow(false)
        val isFiring: StateFlow<Boolean> = _isFiring.asStateFlow()

        private val _firingTriggerAppName = MutableStateFlow("")
        val firingTriggerAppName: StateFlow<String> = _firingTriggerAppName.asStateFlow()

        private val _firingTriggerPackageName = MutableStateFlow("")
        val firingTriggerPackageName: StateFlow<String> = _firingTriggerPackageName.asStateFlow()

        private val _firingTriggerTitle = MutableStateFlow("")
        val firingTriggerTitle: StateFlow<String> = _firingTriggerTitle.asStateFlow()

        private val _firingTriggerText = MutableStateFlow("")
        val firingTriggerText: StateFlow<String> = _firingTriggerText.asStateFlow()

        fun startAlarm(
            context: Context,
            appName: String,
            packageName: String,
            title: String,
            text: String,
            playSound: Boolean,
            vibrate: Boolean,
            ringtoneUri: String
        ) {
            Log.d("AlarmService", "Requesting start alarm for $appName")
            val intent = Intent(context, AlarmService::class.java).apply {
                putExtra(EXTRA_APP_NAME, appName)
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_TEXT, text)
                putExtra(EXTRA_PLAY_SOUND, playSound)
                putExtra(EXTRA_VIBRATE, vibrate)
                putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
            }
            context.startService(intent)
        }

        fun stopAlarm(context: Context) {
            Log.d("AlarmService", "Requesting stop alarm")
            val intent = Intent(context, AlarmService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
