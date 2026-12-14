package com.example.jblcharge4eq

import android.Manifest
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private var isServiceRunning = false

    private lateinit var tvStatus: TextView
    private lateinit var btnToggleService: Button
    private lateinit var seekBass: SeekBar
    private lateinit var seekLow: SeekBar
    private lateinit var seekHigh: SeekBar
    private lateinit var tvBassLabel: TextView
    private lateinit var tvLowLabel: TextView
    private lateinit var tvHighLabel: TextView

    private val requestBluetoothPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) checkJblConnection() else tvStatus.text = "Нет доступа к Bluetooth"
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        btnToggleService = findViewById(R.id.btnToggleService)
        seekBass = findViewById(R.id.seekBass)
        seekLow = findViewById(R.id.seekLow)
        seekHigh = findViewById(R.id.seekHigh)
        tvBassLabel = findViewById(R.id.tvBassLabel)
        tvLowLabel = findViewById(R.id.tvLowLabel)
        tvHighLabel = findViewById(R.id.tvHighLabel)
        val btnPresetJbl = findViewById<Button>(R.id.btnPresetJbl)

        updateLabels()
        checkBluetoothPermissionAndStatus()

        btnToggleService.setOnClickListener {
            if (!isServiceRunning) {
                startBoostService(SoundBoostService.ACTION_START)
                isServiceRunning = true
                btnToggleService.text = "Остановить фоновую работу"
                Toast.makeText(this, "Запущено в фоне", Toast.LENGTH_SHORT).show()
            } else {
                val stopIntent = Intent(this, SoundBoostService::class.java).apply {
                    action = SoundBoostService.ACTION_STOP
                }
                startService(stopIntent)
                isServiceRunning = false
                btnToggleService.text = "Запустить в фоне"
                Toast.makeText(this, "Фоновая работа остановлена", Toast.LENGTH_SHORT).show()
            }
        }

        seekBass.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvBassLabel.text = "Bass Boost: ${progress / 10}%"
                if (isServiceRunning) startBoostService(SoundBoostService.ACTION_UPDATE)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekLow.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val db = (progress - 1500) / 100
                tvLowLabel.text = "Низкие частоты: ${if (db >= 0) "+$db" else "$db"} дБ"
                if (isServiceRunning) startBoostService(SoundBoostService.ACTION_UPDATE)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekHigh.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val db = (progress - 1500) / 100
                tvHighLabel.text = "Высокие частоты: ${if (db >= 0) "+$db" else "$db"} дБ"
                if (isServiceRunning) startBoostService(SoundBoostService.ACTION_UPDATE)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnPresetJbl.setOnClickListener {
            seekBass.progress = 650
            seekLow.progress = 1900
            seekHigh.progress = 1800
            updateLabels()
            if (isServiceRunning) startBoostService(SoundBoostService.ACTION_UPDATE)
            Toast.makeText(this, "Применён пресет JBL Charge 4", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateLabels() {
        tvBassLabel.text = "Bass Boost: ${seekBass.progress / 10}%"
        val lowDb = (seekLow.progress - 1500) / 100
        val highDb = (seekHigh.progress - 1500) / 100
        tvLowLabel.text = "Низкие частоты: ${if (lowDb >= 0) "+$lowDb" else "$lowDb"} дБ"
        tvHighLabel.text = "Высокие частоты: ${if (highDb >= 0) "+$highDb" else "$highDb"} дБ"
    }

    private fun startBoostService(actionName: String) {
        val intent = Intent(this, SoundBoostService::class.java).apply {
            action = actionName
            putExtra(SoundBoostService.EXTRA_BASS, seekBass.progress)
            putExtra(SoundBoostService.EXTRA_LOW, seekLow.progress - 1500)
            putExtra(SoundBoostService.EXTRA_HIGH, seekHigh.progress - 1500)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun checkBluetoothPermissionAndStatus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestBluetoothPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
                return
            }
        }
        checkJblConnection()
    }

    private fun checkJblConnection() {
        val btManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = btManager.adapter
        if (adapter == null || !adapter.isEnabled) {
            tvStatus.text = "Статус: Bluetooth выключен"
            return
        }

        val bondedJbl = adapter.bondedDevices?.firstOrNull {
            it.name?.contains("JBL Charge 4", ignoreCase = true) == true
        }
        val connectedDevices = btManager.getConnectedDevices(BluetoothProfile.GATT)

        tvStatus.text = when {
            bondedJbl != null -> "Колонка в списке: ${bondedJbl.name}"
            connectedDevices.isNotEmpty() -> "Подключено Bluetooth-устройство"
            else -> "JBL Charge 4 не найдена в сопряжённых"
        }
    }
}
