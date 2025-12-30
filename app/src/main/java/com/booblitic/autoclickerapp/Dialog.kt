package com.booblitic.autoclickerapp

import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat


class DialogActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_DIALOG_TYPE = "dialog_type"
        const val DIALOG_OPTIONS = 1

        fun startForOptions(context: android.content.Context) {
            val intent = Intent(context, DialogActivity::class.java).apply {
                putExtra(EXTRA_DIALOG_TYPE, DIALOG_OPTIONS)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupTransparentWindow()
        showOptionsDialog()

        /*setContentView(R.layout.activity_dialog)
        val dialogType = intent.getIntExtra(EXTRA_DIALOG_TYPE, 0)

        when (dialogType) {
            DIALOG_OPTIONS -> showOptionsDialog()
        }*/
    }

    private fun setupTransparentWindow() {
        // Hacer la ventana transparente y sobre otras apps
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)

        val params = window.attributes
        params.apply {
            // Hacer que la actividad se comporte como un diálogo flotante
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            gravity = Gravity.CENTER
            format = PixelFormat.TRANSLUCENT

            // Configurar para que no robe el foco
            flags = flags or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

            // Para versiones modernas
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                type = WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            }
        }
        window.attributes = params
    }

    private fun showOptionsDialog() {
        val optionsDialog = OptionsDialog()
        optionsDialog.setConfigChangeListener { newConfig ->
            // Notificar al servicio que la configuración cambió
            sendBroadcast(Intent("CONFIG_UPDATED").apply {
                putExtra("interval", newConfig.interval)
            })
        }

        optionsDialog.show(supportFragmentManager, "options_dialog")

        // Cerrar la actividad cuando se cierre el diálogo
        optionsDialog.setOnDismissListener {
            finish()
        }
    }

    override fun finish() {
        super.finish()
        // Animación de desvanecimiento al cerrar
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

}