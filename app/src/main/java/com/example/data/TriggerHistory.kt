package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trigger_history")
data class TriggerHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val appName: String,
    val notiTitle: String,
    val notiText: String,
    val timestamp: Long = System.currentTimeMillis()
)
