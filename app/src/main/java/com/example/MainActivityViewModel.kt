package com.example

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppTrigger
import com.example.data.TriggerHistory
import com.example.data.TriggerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppInfo(
    val name: String,
    val packageName: String
)

class MainActivityViewModel(
    application: Application,
    private val repository: TriggerRepository
) : AndroidViewModel(application) {

    // Triggers and History from Room
    val triggers: StateFlow<List<AppTrigger>> = repository.allTriggers
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val history: StateFlow<List<TriggerHistory>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Installed apps list for trigger configuration
    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val _isPermissionGranted = MutableStateFlow(false)
    val isPermissionGranted: StateFlow<Boolean> = _isPermissionGranted.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    init {
        checkPermission()
        loadInstalledApps()
    }

    fun checkPermission() {
        val context = getApplication<Application>().applicationContext
        val isGranted = isNotificationServiceEnabled(context)
        _isPermissionGranted.value = isGranted
    }

    private fun isNotificationServiceEnabled(context: Context): Boolean {
        val pkgName = context.packageName
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        if (!flat.isNullOrEmpty()) {
            val names = flat.split(":")
            for (name in names) {
                val cn = android.content.ComponentName.unflattenFromString(name)
                if (cn != null && cn.packageName == pkgName) {
                    return true
                }
            }
        }
        return false
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingApps.value = true
            try {
                val context = getApplication<Application>().applicationContext
                val pm = context.packageManager
                val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                
                val apps = packages.filter { app ->
                    // Keep user apps and apps with a launch intent (to filter out system clutter)
                    val isUserApp = (app.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0
                    val hasLaunchIntent = pm.getLaunchIntentForPackage(app.packageName) != null
                    isUserApp || hasLaunchIntent
                }.map { app ->
                    val appLabel = app.loadLabel(pm).toString()
                    AppInfo(name = appLabel, packageName = app.packageName)
                }.sortedBy { it.name }

                _installedApps.value = apps
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoadingApps.value = false
            }
        }
    }

    fun addTrigger(packageName: String, appName: String, keyword: String, playSound: Boolean, vibrate: Boolean, ringtoneUri: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getTriggerByPackage(packageName)
            val trigger = existing?.copy(
                keyword = keyword,
                playSound = playSound,
                vibrate = vibrate,
                ringtoneUri = ringtoneUri,
                isEnabled = true
            ) ?: AppTrigger(
                packageName = packageName,
                appName = appName,
                keyword = keyword,
                playSound = playSound,
                vibrate = vibrate,
                ringtoneUri = ringtoneUri,
                isEnabled = true
            )
            repository.insertTrigger(trigger)
        }
    }

    fun toggleTrigger(trigger: AppTrigger) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertTrigger(trigger.copy(isEnabled = !trigger.isEnabled))
        }
    }

    fun deleteTrigger(trigger: AppTrigger) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTrigger(trigger)
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
        }
    }

    fun testTrigger(context: Context, trigger: AppTrigger) {
        // Trigger a fake alarm to test sound & vibration
        AlarmService.startAlarm(
            context = context,
            appName = trigger.appName,
            packageName = trigger.packageName,
            title = "Kiểm tra chuông",
            text = "Đây là thông báo thử nghiệm cho ứng dụng ${trigger.appName}",
            playSound = trigger.playSound,
            vibrate = trigger.vibrate,
            ringtoneUri = trigger.ringtoneUri
        )
    }

    class Factory(
        private val application: Application,
        private val repository: TriggerRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainActivityViewModel::class.java)) {
                return MainActivityViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
