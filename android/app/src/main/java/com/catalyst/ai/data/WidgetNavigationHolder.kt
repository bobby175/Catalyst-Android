package com.catalyst.ai.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object WidgetNavigationHolder {
    const val EXTRA_WIDGET_TARGET = "catalyst_widget_target"

    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending

    fun offer(target: String?) {
        val clean = target?.trim().orEmpty()
        if (clean.isNotBlank()) _pending.value = clean
    }

    fun take(): String? = _pending.value.also { _pending.value = null }
}
