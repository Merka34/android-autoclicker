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
            // Agregar más acciones si es necesario
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            registerReceiver(broadcastReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(broadcastReceiver, filter)
        }
        isRunning = true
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
        /*
        btnToggleClicker.setOnClickListener {
            isAutoClickerActive = !isAutoClickerActive
            btnToggleClicker.setImageResource(if (isAutoClickerActive) R.drawable.pause_17 else R.drawable.play_13)
            //btnToggleClicker.text = if (isAutoClickerActive) "Desactivar Clicker" else "Activar Clicker"

            if (isAutoClickerActive) {
                startAutoClicker()
            } else {
                stopAutoClicker()
            }
        }*/


        // Configurar botones
        btnToggleClicker.setOnClickListener {
            toggleAutoClicker()
        }

        btnClose.setOnClickListener {
            stopSelf()
        }

        btnOptions.setOnClickListener {
            //showOptionsDialog()
            DialogActivity.startForOptions(this)
        }

        btnClose.setOnClickListener {
            stopSelf()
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
                        windowManager.updateViewLayout(bubbleView, bubbleParams)

                        // Actualizar posición del click
                        clickPositionX = bubbleParams.x + 50f // centro del círculo
                        clickPositionY = bubbleParams.y + 50f
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        // Guardar posición final
                        clickPositionX = bubbleParams.x + 50f
                        clickPositionY = bubbleParams.y + 50f
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(bubbleView, bubbleParams)

        // Inicializar posición
        clickPositionX = bubbleParams.x + 50f
        clickPositionY = bubbleParams.y + 50f
    }

    private fun startAutoClicker() {
        /*
        Toast.makeText(this, "AutoClicker activado en: X=$clickPositionX, Y=$clickPositionY",
            Toast.LENGTH_SHORT).show()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            if (AutoClickerService.isServiceActive()) {
                AutoClickerService.stopClicking()
            }
            AutoClickerService.startClicking(clickPositionX, clickPositionY)
        }*/


        val config = ConfigManager.getCurrentConfig()
        clickCount = 0
        //startTime = System.currentTimeMillis()
        isAutoClickerActive = true

        // Usar el intervalo de la configuración
        //if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        AutoClickerService.startClicking(clickPositionX, clickPositionY, config.interval)
        //}

        // Iniciar el ciclo de clicks
        /*
        handler.post(object : Runnable {
            override fun run() {
                if (!isAutoClickerActive) return

                // Verificar límites
                if (!checkLimits()) {
                    stopAutoClicker()
                    return
                }

                // Realizar click
                performClick(clickPositionX, clickPositionY)
                clickCount++

                // Programar siguiente click
                handler.postDelayed(this, config.interval)
            }
        })*/
    }

/*    private fun stopAutoClicker() {
        Toast.makeText(this, "AutoClicker desactivado", Toast.LENGTH_SHORT).show()
        AutoClickerService.stopClicking()
    }*/

    fun toggleAutoClicker() {
        if (isAutoClickerActive) {
            stopAutoClicker()
            btnToggleClicker.setImageResource(R.drawable.play_13)
            //btnToggleClicker.text = "Activar Clicker"
        } else {
            startAutoClicker()
            btnToggleClicker.setImageResource(R.drawable.pause_17)
            //btnToggleClicker.text = "Desactivar Clicker"
        }
    }

    private fun checkLimits(): Boolean {
        val config = ConfigManager.getCurrentConfig()

        // Verificar límite de clicks
        if (!config.isInfinite && clickCount >= config.maxClicks) {
            Toast.makeText(this, "Límite de clicks alcanzado: ${config.maxClicks}", Toast.LENGTH_SHORT).show()
            return false
        }

        // Verificar límite de tiempo
        if (config.useTimeLimit && config.timeLimit > 0) {
            val elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000
            if (elapsedSeconds >= config.timeLimit) {
                Toast.makeText(this, "Límite de tiempo alcanzado: ${config.timeLimit}s", Toast.LENGTH_SHORT).show()
                return false
            }
        }

        return true
    }

    private fun performClick(x: Float, y: Float) {
        /*if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {

        }*/
        // Usar el servicio de accesibilidad para clicks
        if (AutoClickerService.isServiceActive()) {
            AutoClickerService.startClicking(x, y)
        } else {
            // Alternativa: usar InputManager (requiere permisos adicionales)
            simulateClick(x, y)
        }
    }

    private fun simulateClick(x: Float, y: Float) {
        // Implementación básica de simulación de click
        // Nota: Esto requiere permisos adicionales
        try {
            val path = Path()
            path.moveTo(x, y)

            val gestureDescription = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
                .build()

            // Esto solo funciona si el servicio de accesibilidad está activo
            if (AutoClickerService.isServiceActive()) {
                AutoClickerService.startClicking(x, y)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showOptionsDialog() {
        // Necesitamos usar un handler para mostrar el diálogo desde un servicio
        /*
        Handler(Looper.getMainLooper()).post {
            val optionsDialog = OptionsDialog()
            optionsDialog.setConfigChangeListener { newConfig ->
                // Actualizar configuración si el clicker está activo
                if (isAutoClickerActive) {
                    stopAutoClicker()
                    startAutoClicker()
                }
            }

            // Crear un contexto de actividad para mostrar el diálogo
            val context = createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
            val fragmentManager = (context as? AppCompatActivity)?.supportFragmentManager

            fragmentManager?.let {
                optionsDialog.show(it, "options_dialog")
            }
        }*/

        val intent = Intent(this, DialogActivity::class.java).apply {
            putExtra(DialogActivity.EXTRA_DIALOG_TYPE, DialogActivity.DIALOG_OPTIONS)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        startActivity(intent)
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