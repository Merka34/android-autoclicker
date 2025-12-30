package com.booblitic.autoclickerapp

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.fragment.app.DialogFragment

class OptionsDialog : DialogFragment() {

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

    fun setConfigChangeListener(listener: (ClickerConfig) -> Unit) {
        configChangeListener = listener
    }

    private var dismissListener: (() -> Unit)? = null

    fun setOnDismissListener(listener: () -> Unit) {
        dismissListener = listener
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        dismissListener?.invoke()
    }

    @SuppressLint("UseGetLayoutInflater")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val inflater = LayoutInflater.from(requireContext())
        val view = inflater.inflate(R.layout.dialog_options, null)

        setupViews(view)
        loadCurrentConfig()

        return AlertDialog.Builder(requireContext())
            .setTitle("Configuración del AutoClicker")
            .setView(view)
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton("Guardar") { dialog, _ ->
                saveConfig()
                dialog.dismiss()
            }
            .create()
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
        val timeUnits = resources.getStringArray(R.array.time_units)
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, timeUnits)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spIntervalUnit.adapter = adapter
        spTimeUnit.adapter = adapter

        // Configurar listeners
        rgCycleType.setOnCheckedChangeListener { _, checkedId ->
            llMaxClicks.visibility = if (checkedId == R.id.rbLimited) View.VISIBLE else View.GONE
        }

        cbTimeLimit.setOnCheckedChangeListener { _, isChecked ->
            llTimeLimit.visibility = if (isChecked) View.VISIBLE else View.GONE
        }
    }

    private fun loadCurrentConfig() {
        val config = ConfigManager.getCurrentConfig()

        // Convertir intervalo a la unidad más apropiada
        val intervalValue = config.interval
        val intervalUnit = config.typeInterval
        //val (intervalValue, intervalUnit) = convertToHumanReadable(config.interval)
        etInterval.setText(intervalValue.toString())
        spIntervalUnit.setSelection(intervalUnit)

        // Configurar ciclos
        if (config.isInfinite) {
            rbInfinite.isChecked = true
        } else {
            rbLimited.isChecked = true
            etMaxClicks.setText(config.maxClicks.toString())
        }

        // Configurar límite de tiempo
        cbTimeLimit.isChecked = config.useTimeLimit
        if (config.timeLimit > 0) {
            //val (timeValue, timeUnit) = convertSecondsToHumanReadable(config.timeLimit)
            val timeValue = config.timeLimit
            val typeTimeValue = config.typeTime
            etTimeLimit.setText(timeValue.toString())
            spTimeUnit.setSelection(typeTimeValue)
        }
    }

    private fun convertToHumanReadable(milliseconds: Long): Pair<Long, Int> {
        return when {
            milliseconds % 60000 == 0L -> Pair(milliseconds / 60000, 2) // Minutos
            milliseconds % 1000 == 0L -> Pair(milliseconds / 1000, 1)   // Segundos
            else -> Pair(milliseconds, 0)                              // Milisegundos
        }
    }

    private fun convertSecondsToHumanReadable(seconds: Long): Pair<Long, Int> {
        return when {
            seconds % 3600 == 0L -> Pair(seconds / 3600, 2) // Horas (aunque mostramos minutos)
            seconds % 60 == 0L -> Pair(seconds / 60, 2)     // Minutos
            else -> Pair(seconds, 1)                        // Segundos
        }
    }

    private fun convertFromHumanReadable(value: Long, unit: Int): Long {
        return when (unit) {
            0 -> value                    // Milisegundos
            1 -> value * 1000             // Segundos a milisegundos
            2 -> value * 60000            // Minutos a milisegundos
            else -> value
        }
    }

    private fun saveConfig() {
        try {
            val intervalValue = etInterval.text.toString().toLongOrNull() ?: 1000L
            val intervalUnit = spIntervalUnit.selectedItemPosition
            //val intervalMs = convertFromHumanReadable(intervalValue, intervalUnit)

            val isInfinite = rgCycleType.checkedRadioButtonId == R.id.rbInfinite

            val maxClicks = if (!isInfinite) {
                etMaxClicks.text.toString().toIntOrNull() ?: 100
            } else {
                100
            }

            val useTimeLimit = cbTimeLimit.isChecked
            val timeLimitValue = etTimeLimit.text.toString().toLongOrNull() ?: 0L
            val timeUnit = spTimeUnit.selectedItemPosition
            val timeLimitSeconds = timeLimitValue
            /*val timeLimitSeconds = when (timeUnit) {
                0 -> timeLimitValue / 1000      // Milisegundos a segundos
                1 -> timeLimitValue             // Segundos
                2 -> timeLimitValue * 60        // Minutos a segundos
                else -> timeLimitValue
            }*/

            val newConfig = ClickerConfig(
                interval = intervalValue,
                typeInterval = intervalUnit,
                isInfinite = isInfinite,
                maxClicks = maxClicks,
                timeLimit = timeLimitSeconds,
                useTimeLimit = useTimeLimit,
                typeTime = timeUnit
            )

            ConfigManager.saveConfig(newConfig)
            //configChangeListener?.invoke(newConfig)
            ConfigObserver.notifyConfigChanged(newConfig)

        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Error al guardar configuración\n"+e.message,
                Toast.LENGTH_SHORT).show()
        }
    }
}

