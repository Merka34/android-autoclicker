package com.booblitic.autoclickerapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri

class MainActivity : AppCompatActivity() {

    private lateinit var btnToggleFloating: Button
    private lateinit var btnAccessibility: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Inicializar ConfigManager
        ConfigManager.initialize(this)

        // Inicializar vistas usando findViewById
        btnToggleFloating = findViewById(R.id.btnToggleFloating)
        btnAccessibility = findViewById(R.id.btnAccessibility)

        btnToggleFloating.setOnClickListener {
            if (checkOverlayPermission()) {
                toggleFloatingWindow()
            } else {
                requestOverlayPermission()
            }
        }

        btnAccessibility.setOnClickListener {
            requestAccessibilityPermission()
        }
    }

    private fun checkOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun requestOverlayPermission() {
        AlertDialog.Builder(this)
            .setTitle("Permiso requerido")
            .setMessage("Necesitas permitir que la aplicación se muestre sobre otras aplicaciones")
            .setPositiveButton("Aceptar") { _, _ ->
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    "package:$packageName".toUri()
                )
                startActivityForResult(intent, OVERLAY_PERMISSION_REQUEST)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun requestAccessibilityPermission() {
        AlertDialog.Builder(this)
            .setTitle("Permiso de Accesibilidad")
            .setMessage("Para usar el autoclicker, necesitas activar el servicio de accesibilidad:\n\n" +
                    "1. Ve a Configuración → Accesibilidad\n" +
                    "2. Selecciona 'Servicios instalados'\n" +
                    "3. Activa 'AutoClicker App'")
            .setPositiveButton("Abrir Configuración") { _, _ ->
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun toggleFloatingWindow() {
        if (FloatingWindowService.isRunning) {
            stopService(Intent(this, FloatingWindowService::class.java))
            btnToggleFloating.text = getString(R.string.active_window_floating)
        } else {
            startService(Intent(this, FloatingWindowService::class.java))
            btnToggleFloating.text = getString(R.string.inactive_window_floating)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == OVERLAY_PERMISSION_REQUEST) {
            if (checkOverlayPermission()) {
                toggleFloatingWindow()
            }
        }
    }

    companion object {
        private const val OVERLAY_PERMISSION_REQUEST = 1001
    }
}