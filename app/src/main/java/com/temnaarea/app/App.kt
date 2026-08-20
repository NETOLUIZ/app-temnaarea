package com.temnaarea.app

import android.app.Application
import com.temnaarea.app.printer.PrinterManager

class App : Application() {

    lateinit var printerManager: PrinterManager
        private set

    companion object {
        lateinit var instance: App
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        printerManager = PrinterManager(this)
    }
}
