package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_triggers")
data class AppTrigger(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val appName: String,
    val isEnabled: Boolean = true,
    val keyword: String = "",
    val playSound: Boolean = true,
    val vibrate: Boolean = true,
    val ringtoneUri: String = ""
)
