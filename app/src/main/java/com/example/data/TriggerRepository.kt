package com.example.data

import kotlinx.coroutines.flow.Flow

class TriggerRepository(private val triggerDao: TriggerDao) {
    val allTriggers: Flow<List<AppTrigger>> = triggerDao.getAllTriggersFlow()
    val allHistory: Flow<List<TriggerHistory>> = triggerDao.getAllHistoryFlow()

    suspend fun getEnabledTriggers(): List<AppTrigger> = triggerDao.getEnabledTriggers()

    suspend fun insertTrigger(trigger: AppTrigger) {
        triggerDao.insertTrigger(trigger)
    }

    suspend fun updateTrigger(trigger: AppTrigger) {
        triggerDao.updateTrigger(trigger)
    }

    suspend fun deleteTrigger(trigger: AppTrigger) {
        triggerDao.deleteTrigger(trigger)
    }

    suspend fun getTriggerByPackage(packageName: String): AppTrigger? {
        return triggerDao.getTriggerByPackage(packageName)
    }

    suspend fun insertHistory(history: TriggerHistory) {
        triggerDao.insertHistory(history)
    }

    suspend fun clearHistory() {
        triggerDao.clearHistory()
    }
}
