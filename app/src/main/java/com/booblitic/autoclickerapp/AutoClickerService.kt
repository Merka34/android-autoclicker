package com.booblitic.autoclickerapp

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView


@SuppressLint("AccessibilityPolicy")
class AutoClickerService : AccessibilityService(), ConfigChangeListener {

    @Volatile private var isActive = false
    private var clickX = 0f
    private var clickY = 0f
    private var clickCount = 0
    private var startTime: Long = 0
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private lateinit var tvPosition: TextView
    private var currentInterval = 1000L
    private var timeLimitSeg = 0L
    private var configClick: ClickerConfig = ConfigManager.getCurrentConfig();

    private var configLoaded: Boolean = false;
    private var configIntervalClick: Long = 1000L;
    private var configIsInfiniteClick: Boolean = true;
    private var configIsLimitTime: Boolean = false;
    private var configTypeIntervalUnit: Int = 0;
    private var configTypeTimeUnit: Int = 0;
    private var configTimeLimit: Long = 0L;
    private var configLimitClick: Int = 0;


    companion object {
        @SuppressLint("StaticFieldLeak")
        private var instance: AutoClickerService? = null

        const val ACTION_UPDATE_CONFIG = "com.example.autoclicker.ACTION_UPDATE_CONFIG"
        const val DATA_UPDATE_INVERVAL = "config_update_data_interval"
        const val DATA_UPDATE_TYPE_INVERVAL = "config_update_data_type_interval"

        fun startClicking(x: Float, y: Float, interval: Long = 1000L) {
            instance?.startAutoClicker(x, y, interval)
        }

        fun stopClicking() {
            instance?.stopAutoClicker()
        }

        fun isServiceActive(): Boolean {
            return instance?.isActive == true
        }
    }

    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {

        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate() {
        super.onCreate()
        handler.post(updateConfigAutoClick)


        val filter = IntentFilter().apply {
            addAction(ACTION_UPDATE_CONFIG)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            registerReceiver(broadcastReceiver, filter, RECEIVER_EXPORTED)
        else
            registerReceiver(broadcastReceiver, filter)

    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        ConfigObserver.registerListener(this)
        instance = this
    }

    private fun createOverlayView() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            else
                type = WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY

            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            width = WindowManager.LayoutParams.WRAP_CONTENT
            height = WindowManager.LayoutParams.WRAP_CONTENT
        }

        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        overlayView = inflater.inflate(R.layout.clicker_overlay, null)
        tvPosition = overlayView.findViewById(R.id.tvPosition)

        windowManager.addView(overlayView, params)
        overlayView.visibility = View.GONE
    }

    private val updateConfigAutoClick = object : Runnable {
        override fun run() {
            val optionsDialog = OptionsDialog()
            optionsDialog.setConfigChangeListener { newConfig ->
                configLoaded = true;
                configIsInfiniteClick = newConfig.isInfinite
                configIsLimitTime = newConfig.useTimeLimit
                configIntervalClick = newConfig.interval
                configTypeIntervalUnit = newConfig.typeInterval
                configTypeTimeUnit = newConfig.typeTime
                configLimitClick = newConfig.maxClicks
                configTimeLimit = newConfig.timeLimit
            }
        }
    }

    private val autoClickRunnable = object : Runnable {
        override fun run(){
            if (isActive) {
                performClick(clickX, clickY)
                handler.postDelayed(this, currentInterval)
                clickCount++
                if(!configIsInfiniteClick && clickCount >= configLimitClick) {
                    callHangUpInServiceA()
                }
                if(configIsLimitTime && configTimeLimit>0) {
                    if(System.currentTimeMillis() >= startTime + timeLimitSeg){
                        callHangUpInServiceA()
                    }
                }
            }
        }
    }

    private fun callHangUpInServiceA(data: String = "Desde AutoClicker") {
        val intent = Intent(FloatingWindowService.ACTION_HANG_UP).apply {
            putExtra(FloatingWindowService.EXTRA_DATA, data)
        }

        // Enviar broadcast
        sendBroadcast(intent)

        // Opcional: también puedes usar LocalBroadcastManager para comunicación interna
        // LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
    }

    fun startAutoClicker(x: Float, y: Float, interval: Long = 1000L) {
        if(!configLoaded){
            configClick = ConfigManager.getCurrentConfig()
            configLoaded = true;
            configIsInfiniteClick = configClick.isInfinite
            configIsLimitTime = configClick.useTimeLimit
            configIntervalClick = configClick.interval
            configTypeIntervalUnit = configClick.typeInterval
            configTypeTimeUnit = configClick.typeTime
            configLimitClick = configClick.maxClicks
            configTimeLimit = configClick.timeLimit
        }
        isActive = true
        clickX = x
        clickY = y
        currentInterval = getTimeInterval(configIntervalClick)
        startTime = System.currentTimeMillis()
        clickCount = 0
        timeLimitSeg = getTimeLimit()
        handler.post(autoClickRunnable)
    }

    fun getTimeInterval(value: Long): Long {
        if(configTypeIntervalUnit == 0)
            return value
        else if (configTypeIntervalUnit == 1)
            return value * 1000
        else if (configTypeIntervalUnit == 2)
            return value * 60000
        return 1000L
    }

    fun getTimeLimit(): Long {
        if(configTypeTimeUnit == 0)
            return configTimeLimit
        else if (configTypeTimeUnit == 1)
            return configTimeLimit  * 1000
        else if (configTypeTimeUnit == 2)
            return configTimeLimit * 60000
        return 1000L
    }

    fun stopAutoClicker() {
        isActive = false
        handler.removeCallbacksAndMessages(autoClickRunnable)
    }

    //@RequiresApi(Build.VERSION_CODES.N)
    private fun performClick(x: Float, y: Float) {
        val path = Path()
        path.moveTo(x, y)
        val gestureDescription = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        dispatchGesture(gestureDescription, null, null)
    }

    private fun updatePositionText() {
        tvPosition.text = "Posición: X=${clickX.toInt()}, Y=${clickY.toInt()}"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Podemos monitorear eventos si es necesario
    }

    override fun onInterrupt() {
        stopAutoClicker()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAutoClicker()
        handler.removeCallbacksAndMessages(updateConfigAutoClick)
        handler.removeCallbacksAndMessages(autoClickRunnable)
        ConfigObserver.unregisterListener(this)
        instance = null
    }

    override fun onConfigChanged(newConfig: ClickerConfig) {
        configClick = ConfigManager.getCurrentConfig()
        configLoaded = true;
        configIsInfiniteClick = newConfig.isInfinite
        configIsLimitTime = newConfig.useTimeLimit
        configIntervalClick = newConfig.interval
        configTypeIntervalUnit = newConfig.typeInterval
        configTypeTimeUnit = newConfig.typeTime
        configLimitClick = newConfig.maxClicks
        configTimeLimit = newConfig.timeLimit
    }
}