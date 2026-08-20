package com.temnaarea.app.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.temnaarea.app.databinding.ItemPrinterDeviceBinding
import com.temnaarea.app.printer.model.PrinterDevice

class PrinterAdapter(
    private val onDeviceClick: (PrinterDevice) -> Unit
) : RecyclerView.Adapter<PrinterAdapter.PrinterViewHolder>() {

    private val devices = mutableListOf<PrinterDevice>()

    fun updateList(newDevices: List<PrinterDevice>) {
        devices.clear()
        devices.addAll(newDevices)
        notifyDataSetChanged()
    }

    fun addDevice(device: PrinterDevice) {
        val existingIndex = devices.indexOfFirst { it.address == device.address }
        if (existingIndex >= 0) {
            devices[existingIndex] = device
            notifyItemChanged(existingIndex)
        } else {
            devices.add(device)
            notifyItemInserted(devices.size - 1)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PrinterViewHolder {
        val binding = ItemPrinterDeviceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PrinterViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PrinterViewHolder, position: Int) {
        holder.bind(devices[position])
    }

    override fun getItemCount(): Int = devices.size

    inner class PrinterViewHolder(
        private val binding: ItemPrinterDeviceBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(device: PrinterDevice) {
            binding.tvDeviceName.text = device.name
            binding.tvDeviceAddress.text = device.address

            binding.btnConnect.setOnClickListener {
                onDeviceClick(device)
            }
            binding.root.setOnClickListener {
                onDeviceClick(device)
            }
        }
    }
}
