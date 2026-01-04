package com.booblitic.autoclickerapp

import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.*
import android.widget.ImageButton
import android.widget.Toast


class FloatingWindowService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private lateinit var bubbleView: View
    private lateinit var btnToggleClicker: ImageButton
    private lateinit var btnClose: ImageButton
    private var clickPositionX = 0f
    private var clickPositionY = 0f
    private var isAutoClickerActive = false

    private val handler = Handler(Looper.getMainLooper())

    private lateinit var btnOptions: ImageButton
    private var clickCount = 0
    private var startTime: Long = 0

    private var screenWidth = 0
    private var screenHeight = 0
    private var statusBarHeight = 0
    private var navigationBarHeight = 0

    companion object {
        const val ACTION_HANG_UP = "com.example.autoclicker.ACTION_HANG_UP"
        const val EXTRA_DATA = "extra_data"
        var isRunning = false

        var instance: FloatingWindowService? = null
            private set
    }

    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            toggleAutoClicker()
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createFloatingWindow()
        createBubbleView()

        val filter = IntentFilter().apply {
            addAction(ACTION_HANG_UP)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            registerReceiver(broadcastReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(broadcastReceiver, filter)
        }

        getScreenDimensions()

        isRunning = true
    }

    private fun getScreenDimensions() {
        // Obtener dimensiones de pantalla
        val displayMetrics = DisplayMetrics()
        val windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val defaultDisplay = windowManager.defaultDisplay

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowMetrics = windowManager.currentWindowMetrics
            val bounds = windowMetrics.bounds
            screenWidth = bounds.width()
            screenHeight = bounds.height()
        } else {
            defaultDisplay.getMetrics(displayMetrics)
            screenWidth = displayMetrics.widthPixels
            screenHeight = displayMetrics.heightPixels
        }

        // Obtener altura de barra de estado
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        statusBarHeight = if (resourceId > 0) {
            resources.getDimensionPixelSize(resourceId)
        } else {
            0
        }

        // Obtener altura de barra de navegación
        val navResourceId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        navigationBarHeight = if (navResourceId > 0) {
            resources.getDimensionPixelSize(navResourceId)
        } else {
            0
        }
    }

    private fun createFloatingWindow() {
        val layoutParams = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            )
        } else {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            )
        }


        layoutParams.gravity = Gravity.TOP or Gravity.START
        layoutParams.x = 100
        layoutParams.y = 100

        val inflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        floatingView = inflater.inflate(R.layout.floating_window, null)


        btnOptions = floatingView.findViewById(R.id.btnOptions)

        btnToggleClicker = floatingView.findViewById(R.id.btnToggleClicker)
        btnClose = floatingView.findViewById(R.id.btnClose)

        btnToggleClicker.setOnClickListener {
            toggleAutoClicker()
        }

        btnClose.setOnClickListener {
            if(isAutoClickerActive)
                stopAutoClicker()
            stopSelf()
        }

        btnOptions.setOnClickListener {
            DialogActivity.startForOptions(this)
        }

        // Hacer la ventana arrastrable
        floatingView.setOnTouchListener(object : View.OnTouchListener {
            private var initialX: Int = 0
            private var initialY: Int = 0
            private var initialTouchX: Float = 0f
            private var initialTouchY: Float = 0f

            @SuppressLint("ClickableViewAccessibility")
            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = layoutParams.x
                        initialY = layoutParams.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        layoutParams.x = initialX + (event.rawX - initialTouchX).toInt()
                        layoutParams.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(floatingView, layoutParams)
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(floatingView, layoutParams)
    }

    private fun createBubbleView() {
        val bubbleParams = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams(
                100,
                100,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            )
        } else {
            WindowManager.LayoutParams(
                100,
                100,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            )
        }

        bubbleParams.gravity = Gravity.TOP or Gravity.START
        bubbleParams.x = 500
        bubbleParams.y = 500

        bubbleView = View(this)
        bubbleView.setBackgroundResource(R.drawable.circle_background)

        bubbleView.setOnTouchListener(object : View.OnTouchListener {
            private var initialX: Int = 0
            private var initialY: Int = 0
            private var initialTouchX: Float = 0f
            private var initialTouchY: Float = 0f

            @SuppressLint("ClickableViewAccessibility")
            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = bubbleParams.x
                        initialY = bubbleParams.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        bubbleParams.x = initialX + (event.rawX - initialTouchX).toInt()
                        bubbleParams.y = initialY + (event.rawY - initialTouchY).toInt()

                        // Limitar a los bordes de la pantalla
                        bubbleParams.x = bubbleParams.x.coerceIn(0, screenWidth - bubbleParams.width)
                        bubbleParams.y = bubbleParams.y.coerceIn(
                            statusBarHeight,
                            screenHeight - navigationBarHeight - bubbleParams.height
                        )
                        windowManager.updateViewLayout(bubbleView, bubbleParams)

                        // Calcular posición CENTRAL del círculo
                        clickPositionX = bubbleParams.x + (bubbleParams.width / 2f)
                        clickPositionY = bubbleParams.y + (bubbleParams.height / 2f)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        // Guardar posición final
                        clickPositionX = bubbleParams.x + (bubbleParams.width / 2f)
                        clickPositionY = bubbleParams.y + (bubbleParams.height / 2f)
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(bubbleView, bubbleParams)

        clickPositionX = bubbleParams.x + (bubbleParams.width / 2f)
        clickPositionY = bubbleParams.y + (bubbleParams.height / 2f)
    }

    private fun startAutoClicker() {
        val config = ConfigManager.getCurrentConfig()
        clickCount = 0
        isAutoClickerActive = true
        AutoClickerService.startClicking(clickPositionX, clickPositionY, config.interval)
    }
    fun toggleAutoClicker() {
        if (isAutoClickerActive) {
            stopAutoClicker()
            btnToggleClicker.setImageResource(R.drawable.play_13)
        } else {
            startAutoClicker()
            btnToggleClicker.setImageResource(R.drawable.pause_17)
        }
    }

    private fun stopAutoClicker() {
        isAutoClickerActive = false
        AutoClickerService.stopClicking()
        handler.removeCallbacksAndMessages(null)
        btnToggleClicker.setImageResource(R.drawable.play_13)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::floatingView.isInitialized) {
            windowManager.removeView(floatingView)
        }
        if (::bubbleView.isInitialized) {
            windowManager.removeView(bubbleView)
        }
        unregisterReceiver(broadcastReceiver)
        isRunning = false
    }

    override fun onBind(intent: Intent?): IBinder? = null
}