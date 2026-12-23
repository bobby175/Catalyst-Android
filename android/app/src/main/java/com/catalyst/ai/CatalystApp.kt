package com.catalyst.ai

import android.app.Application
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.DefaultAppContainer

class CatalystApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)

        // Schedule background workers
        com.catalyst.ai.worker.Scheduler.scheduleAll(this)
        val s = container.settingsRepository.get()
        if (s.reminderEnabled) {
            com.catalyst.ai.worker.Scheduler.scheduleDailyReminder(this, s.reminderTime)
        }
        com.catalyst.ai.widget.WidgetUpdater.scheduleRefresh(this, delayMs = 200L)
    }
}
