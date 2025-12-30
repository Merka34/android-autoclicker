package com.booblitic.autoclickerapp

interface ConfigChangeListener {
    fun onConfigChanged(newConfig: ClickerConfig)
}

object ConfigObserver {
    private val listeners = mutableListOf<ConfigChangeListener>()

    fun registerListener(listener: ConfigChangeListener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
    }

    fun unregisterListener(listener: ConfigChangeListener) {
        listeners.remove(listener)
    }

    fun notifyConfigChanged(newConfig: ClickerConfig) {
        listeners.forEach { listener ->
            try {
                listener.onConfigChanged(newConfig)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}