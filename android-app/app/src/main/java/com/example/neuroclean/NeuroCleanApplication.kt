package com.example.neuroclean

import android.app.Application

class NeuroCleanApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: NeuroCleanApplication
            private set
    }
}
