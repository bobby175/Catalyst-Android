package com.catalyst.ai.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? CatalystApp
                val settings = app?.container?.settingsRepository ?: SettingsRepository(context)
                when (intent.action) {
                    WidgetUpdater.ACTION_TOGGLE_HIDE_BALANCE -> {
                        settings.setHideBalance(!settings.get().hideBalance)
                        WidgetUpdater.refreshAllBlocking(context)
                    }
                    WidgetUpdater.ACTION_TOGGLE_NO_SPEND -> {
                        settings.toggleNoSpendCheckIn(todayIso())
                        WidgetUpdater.refreshAllBlocking(context)
                    }
                    WidgetUpdater.ACTION_REFRESH_CRYPTO -> {
                        runCatching { app?.container?.cryptoRepository?.refreshPrices(forceRefresh = true) }
                        WidgetUpdater.refreshAllBlocking(context)
                    }
                    WidgetUpdater.ACTION_REFRESH_ALL -> {
                        WidgetUpdater.refreshAllBlocking(context)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
