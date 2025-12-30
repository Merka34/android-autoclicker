package com.booblitic.autoclickerapp

import android.app.Dialog
import android.os.Build
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.DialogFragment
class OptionsDialogFragment : DialogFragment() {

    private lateinit var etInterval: EditText
    private lateinit var spIntervalUnit: Spinner
    private lateinit var rgCycleType: RadioGroup
    private lateinit var rbInfinite: RadioButton
    private lateinit var rbLimited: RadioButton
    private lateinit var llMaxClicks: LinearLayout
    private lateinit var etMaxClicks: EditText
    private lateinit var cbTimeLimit: CheckBox
    private lateinit var llTimeLimit: LinearLayout
    private lateinit var etTimeLimit: EditText
    private lateinit var spTimeUnit: Spinner

    private var configChangeListener: ((ClickerConfig) -> Unit)? = null
    private var dismissListener: (() -> Unit)? = null

    fun setConfigChangeListener(listener: (ClickerConfig) -> Unit) {
        configChangeListener = listener
    }

    fun setOnDismissListener(listener: () -> Unit) {
        dismissListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        // Crear diálogo personalizado
        val dialog = Dialog(requireContext(), R.style.TransparentDialog)

        // Inflar layout
        val view = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_options, null)

        setupViews(view)
        loadCurrentConfig()
        setupDialogButtons(view)

        // Configurar el diálogo
        dialog.setContentView(view)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)

        // Configurar tamaño y posición
        val window = dialog.window
        window?.apply {
            setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)

            // Configurar para que se muestre sobre otras apps
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            } else {
                setType(WindowManager.LayoutParams.TYPE_SYSTEM_ALERT)
            }

            // Hacer transparente
            setBackgroundDrawableResource(android.R.color.transparent)

            // Configurar flags para no robar foco
            attributes = attributes.apply {
                flags = flags or
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            }
        }

        return dialog
    }

    override fun onStart() {
        super.onStart()

        // Configurar para que toques fuera cierren el diálogo
        dialog?.window?.setFlags(
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        )
    }

    private fun setupViews(view: View) {
        etInterval = view.findViewById(R.id.etInterval)
        spIntervalUnit = view.findViewById(R.id.spIntervalUnit)
        rgCycleType = view.findViewById(R.id.rgCycleType)
        rbInfinite = view.findViewById(R.id.rbInfinite)
        rbLimited = view.findViewById(R.id.rbLimited)
        llMaxClicks = view.findViewById(R.id.llMaxClicks)
        etMaxClicks = view.findViewById(R.id.etMaxClicks)
        cbTimeLimit = view.findViewById(R.id.cbTimeLimit)
        llTimeLimit = view.findViewById(R.id.llTimeLimit)
        etTimeLimit = view.findViewById(R.id.etTimeLimit)
        spTimeUnit = view.findViewById(R.id.spTimeUnit)

        // Configurar spinners
        val timeUnits = arrayOf("Milisegundos", "Segundos", "Minutos")
        val adapter = ArrayAdapter(requireContext(),
            android.R.layout.simple_spinner_item, timeUnits)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spIntervalUnit.adapter = adapter
        spTimeUnit.adapter = adapter

        // Listeners
        rgCycleType.setOnCheckedChangeListener { _, checkedId ->
            llMaxClicks.visibility = if (checkedId == R.id.rbLimited)
                View.VISIBLE else View.GONE
        }

        cbTimeLimit.setOnCheckedChangeListener { _, isChecked ->
            llTimeLimit.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        // Botón de cerrar (X) en la esquina
        view.findViewById<TextView>(R.id.btnCloseDialog)?.setOnClickListener {
            dismiss()
        }
    }

    private fun setupDialogButtons(view: View) {
        view.findViewById<Button>(R.id.btnSave)?.setOnClickListener {
            saveConfig()
            dismiss()
        }

        view.findViewById<Button>(R.id.btnCancel)?.setOnClickListener {
            dismiss()
        }
    }

    private fun loadCurrentConfig() {
        val config = ConfigManager.getCurrentConfig()

        // Intervalo
        val (intervalValue, intervalUnit) = convertToHumanReadable(config.interval)
        etInterval.setText(intervalValue.toString())
        spIntervalUnit.setSelection(intervalUnit)

        // Ciclos
        if (config.isInfinite) {
            rbInfinite.isChecked = true
        } else {
            rbLimited.isChecked = true
            etMaxClicks.setText(config.maxClicks.toString())
        }

        // Límite de tiempo
        cbTimeLimit.isChecked = config.useTimeLimit
        if (config.timeLimit > 0) {
            val (timeValue, timeUnit) = convertSecondsToHumanReadable(config.timeLimit)
            etTimeLimit.setText(timeValue.toString())
            spTimeUnit.setSelection(timeUnit)
        }
    }

    private fun convertToHumanReadable(milliseconds: Long): Pair<Double, Int> {
        return when {
            milliseconds >= 60000 -> Pair(milliseconds / 60000.0, 2) // Minutos
            milliseconds >= 1000 -> Pair(milliseconds / 1000.0, 1)   // Segundos
            else -> Pair(milliseconds.toDouble(), 0)                 // Milisegundos
        }
    }

    private fun convertSecondsToHumanReadable(seconds: Long): Pair<Double, Int> {
        return when {
            seconds >= 3600 -> Pair(seconds / 3600.0, 2)   // Horas (mostrar como minutos)
            seconds >= 60 -> Pair(seconds / 60.0, 2)       // Minutos
            else -> Pair(seconds.toDouble(), 1)            // Segundos
        }
    }

    private fun saveConfig() {
        try {
            val intervalValue = etInterval.text.toString().toDoubleOrNull() ?: 1.0
            val intervalUnit = spIntervalUnit.selectedItemPosition
            val intervalMs = when (intervalUnit) {
                0 -> intervalValue.toLong()                     // Milisegundos
                1 -> (intervalValue * 1000).toLong()           // Segundos
                2 -> (intervalValue * 60000).toLong()          // Minutos
                else -> (intervalValue * 1000).toLong()
            }

            val isInfinite = rgCycleType.checkedRadioButtonId == R.id.rbInfinite
            val maxClicks = if (!isInfinite) {
                etMaxClicks.text.toString().toIntOrNull() ?: 100
            } else {
                100
            }

            val useTimeLimit = cbTimeLimit.isChecked
            val timeLimitValue = etTimeLimit.text.toString().toDoubleOrNull() ?: 0.0
            val timeUnit = spTimeUnit.selectedItemPosition
            val timeLimitSeconds = when (timeUnit) {
                0 -> (timeLimitValue / 1000).toLong()     // Milisegundos a segundos
                1 -> timeLimitValue.toLong()              // Segundos
                2 -> (timeLimitValue * 60).toLong()       // Minutos a segundos
                else -> timeLimitValue.toLong()
            }

            val newConfig = ClickerConfig(
                interval = intervalMs,
                isInfinite = isInfinite,
                maxClicks = maxClicks,
                timeLimit = timeLimitSeconds,
                useTimeLimit = useTimeLimit
            )

            ConfigManager.saveConfig(newConfig)
            configChangeListener?.invoke(newConfig)

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDismiss(dialog: android.content.DialogInterface) {
        super.onDismiss(dialog)
        dismissListener?.invoke()
    }
}