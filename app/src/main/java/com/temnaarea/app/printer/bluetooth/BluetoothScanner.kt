package com.temnaarea.app.printer.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.temnaarea.app.printer.model.PrinterDevice
import com.temnaarea.app.printer.model.PrinterType

class BluetoothScanner(
    private val context: Context,
    private val bluetoothAdapter: BluetoothAdapter?
) {

    private var isScanning = false
    private var discoveryReceiver: BroadcastReceiver? = null

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<PrinterDevice> {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            return emptyList()
        }

        val bondedDevices: Set<BluetoothDevice> = bluetoothAdapter.bondedDevices ?: return emptyList()
        return bondedDevices.map { device ->
            PrinterDevice(
                name = device.name ?: "Dispositivo Desconhecido",
                address = device.address,
                type = PrinterType.BLUETOOTH,
                isBonded = true,
                isConnected = false
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery(
        onDeviceFound: (PrinterDevice) -> Unit,
        onDiscoveryFinished: () -> Unit
    ) {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            onDiscoveryFinished()
            return
        }

        stopDiscovery()

        val foundAddresses = mutableSetOf<String>()

        discoveryReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        if (device != null && device.address != null && !foundAddresses.contains(device.address)) {
                            foundAddresses.add(device.address)
                            val name = device.name ?: "Impressora (${device.address.takeLast(5)})"
                            onDeviceFound(
                                PrinterDevice(
                                    name = name,
                                    address = device.address,
                                    type = PrinterType.BLUETOOTH,
                                    isBonded = device.bondState == BluetoothDevice.BOND_BONDED,
                                    isConnected = false
                                )
                            )
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        isScanning = false
                        onDiscoveryFinished()
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }

        context.registerReceiver(discoveryReceiver, filter)
        isScanning = true
        bluetoothAdapter.startDiscovery()
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        if (isScanning && bluetoothAdapter != null) {
            try {
                bluetoothAdapter.cancelDiscovery()
            } catch (_: Exception) {}
        }

        if (discoveryReceiver != null) {
            try {
                context.unregisterReceiver(discoveryReceiver)
            } catch (_: Exception) {}
            discoveryReceiver = null
        }
        isScanning = false
    }
}
