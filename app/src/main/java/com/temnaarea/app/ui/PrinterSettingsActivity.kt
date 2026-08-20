package com.temnaarea.app.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.temnaarea.app.App
import com.temnaarea.app.R
import com.temnaarea.app.databinding.ActivityPrinterSettingsBinding
import com.temnaarea.app.printer.model.PrinterDevice
import com.temnaarea.app.ui.adapter.PrinterAdapter
import com.temnaarea.app.util.PermissionHelper
import kotlinx.coroutines.launch

class PrinterSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPrinterSettingsBinding
    private val printerManager get() = App.instance.printerManager
    private lateinit var adapter: PrinterAdapter

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            startDeviceScan()
        } else {
            Toast.makeText(this, R.string.printer_permission_required, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrinterSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.printer_settings_title)

        setupRecyclerView()
        setupListeners()
        refreshCurrentStatus()
        loadPairedDevices()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupRecyclerView() {
        adapter = PrinterAdapter { selectedDevice ->
            connectAndSetDefault(selectedDevice)
        }
        binding.recyclerDevices.layoutManager = LinearLayoutManager(this)
        binding.recyclerDevices.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnScanPrinters.setOnClickListener {
            if (PermissionHelper.hasBluetoothPermissions(this)) {
                startDeviceScan()
            } else {
                bluetoothPermissionLauncher.launch(PermissionHelper.getRequiredBluetoothPermissions())
            }
        }

        binding.btnTestPrint.setOnClickListener {
            lifecycleScope.launch {
                binding.btnTestPrint.isEnabled = false
                val result = printerManager.printTest()
                binding.btnTestPrint.isEnabled = true

                if (result.isSuccess) {
                    Toast.makeText(this@PrinterSettingsActivity, R.string.printer_test_success, Toast.LENGTH_SHORT).show()
                } else {
                    val err = result.exceptionOrNull()?.message ?: "Erro desconhecido"
                    Toast.makeText(this@PrinterSettingsActivity, "${getString(R.string.printer_test_failed)}$err", Toast.LENGTH_LONG).show()
                }
                refreshCurrentStatus()
            }
        }

        binding.btnDisconnect.setOnClickListener {
            printerManager.disconnect()
            refreshCurrentStatus()
            Toast.makeText(this, "Impressora desconectada.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshCurrentStatus() {
        val status = printerManager.getStatus()
        val defaultName = printerManager.getDefaultPrinterName()
        val defaultAddress = printerManager.getDefaultPrinterAddress()

        if (defaultAddress.isNullOrBlank()) {
            binding.tvCurrentPrinterName.text = getString(R.string.printer_not_configured)
            binding.tvStatusText.text = getString(R.string.printer_status_disconnected)
            binding.viewStatusDot.setBackgroundResource(R.drawable.bg_status_disconnected)
            binding.btnTestPrint.isEnabled = false
            binding.btnDisconnect.isEnabled = false
        } else {
            binding.tvCurrentPrinterName.text = "$defaultName ($defaultAddress)"
            binding.btnTestPrint.isEnabled = true
            binding.btnDisconnect.isEnabled = true

            if (status.isConnected) {
                binding.tvStatusText.text = getString(R.string.printer_status_connected)
                binding.viewStatusDot.setBackgroundResource(R.drawable.bg_status_connected)
            } else {
                binding.tvStatusText.text = "Configurada (${status.paperWidth}mm)"
                binding.viewStatusDot.setBackgroundResource(R.drawable.bg_status_pending)
            }
        }
    }

    private fun loadPairedDevices() {
        if (PermissionHelper.hasBluetoothPermissions(this)) {
            val paired = printerManager.bluetoothScanner.getPairedDevices()
            adapter.updateList(paired)
        }
    }

    private fun startDeviceScan() {
        binding.progressBarScan.visibility = View.VISIBLE
        binding.btnScanPrinters.isEnabled = false

        loadPairedDevices()

        printerManager.bluetoothScanner.startDiscovery(
            onDeviceFound = { device ->
                runOnUiThread {
                    adapter.addDevice(device)
                }
            },
            onDiscoveryFinished = {
                runOnUiThread {
                    binding.progressBarScan.visibility = View.GONE
                    binding.btnScanPrinters.isEnabled = true
                }
            }
        )
    }

    private fun connectAndSetDefault(device: PrinterDevice) {
        printerManager.setDefaultPrinter(device)
        refreshCurrentStatus()

        lifecycleScope.launch {
            Toast.makeText(this@PrinterSettingsActivity, "Conectando à ${device.name}...", Toast.LENGTH_SHORT).show()
            val res = printerManager.connect()
            if (res.isSuccess) {
                Toast.makeText(this@PrinterSettingsActivity, "Impressora padrão configurada com sucesso!", Toast.LENGTH_SHORT).show()
            } else {
                val err = res.exceptionOrNull()?.message ?: ""
                Toast.makeText(this@PrinterSettingsActivity, "Configurada. (Conexão será estabelecida ao imprimir: $err)", Toast.LENGTH_LONG).show()
            }
            refreshCurrentStatus()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        printerManager.bluetoothScanner.stopDiscovery()
    }
}
