package com.raspberry.client

import android.app.Application
import com.raspberry.client.data.LauncherRepository

class RaspberryApp : Application() {
    lateinit var repository: LauncherRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LauncherRepository(applicationContext)
    }
}
