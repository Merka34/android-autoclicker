package com.booblitic.autoclickerapp


import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class ClickerConfig(
    val interval: Long = 1000L, // en milisegundos
    val typeInterval: Int = 0,
    val isInfinite: Boolean = true,
    val maxClicks: Int = 100,
    val timeLimit: Long = 0L, // en segundos, 0 = sin límite
    val typeTime: Int = 0,
    val useTimeLimit: Boolean = false
)

object ConfigManager {
    private lateinit var sharedPreferences: SharedPreferences
    private val _configFlow = MutableStateFlow(ClickerConfig())
    val configFlow: StateFlow<ClickerConfig> = _configFlow

    private const val PREFS_NAME = "autoclicker_config"
    private const val KEY_INTERVAL = "interval"
    private const val KEY_IS_INFINITE = "is_infinite"
    private const val KEY_MAX_CLICKS = "max_clicks"
    private const val KEY_TIME_LIMIT = "time_limit"

    private const val KEY_TYPE_INTERVAL = "type_interval"

    private const val KEY_TYPE_TIME = "type_time"
    private const val KEY_USE_TIME_LIMIT = "use_time_limit"

    fun initialize(context: Context) {
        sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadConfig()
    }

    private fun loadConfig() {
        val config = ClickerConfig(
            interval = sharedPreferences.getLong(KEY_INTERVAL, 1000L),
            isInfinite = sharedPreferences.getBoolean(KEY_IS_INFINITE, true),
            maxClicks = sharedPreferences.getInt(KEY_MAX_CLICKS, 100),
            timeLimit = sharedPreferences.getLong(KEY_TIME_LIMIT, 0L),
            useTimeLimit = sharedPreferences.getBoolean(KEY_USE_TIME_LIMIT, false),
            typeTime = sharedPreferences.getInt(KEY_TYPE_TIME, 0),
            typeInterval = sharedPreferences.getInt(KEY_TYPE_INTERVAL, 0)
        )
        _configFlow.value = config
    }

    fun saveConfig(config: ClickerConfig) {
        with(sharedPreferences.edit()) {
            putLong(KEY_INTERVAL, config.interval)
            putBoolean(KEY_IS_INFINITE, config.isInfinite)
            putInt(KEY_MAX_CLICKS, config.maxClicks)
            putLong(KEY_TIME_LIMIT, config.timeLimit)
            putBoolean(KEY_USE_TIME_LIMIT, config.useTimeLimit)
            putInt(KEY_TYPE_TIME, config.typeTime)
            putInt(KEY_TYPE_INTERVAL, config.typeInterval)
            apply()
        }
        _configFlow.value = config
    }

    fun getCurrentConfig(): ClickerConfig {
        return _configFlow.value
    }
}