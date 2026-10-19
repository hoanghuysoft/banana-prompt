package com.techfox.bananaprompt

import android.app.Application
import com.techfox.bananaprompt.data.db.AppDatabase

class BananaPromptApp : Application() {
    lateinit var database: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = AppDatabase.getInstance(this)
    }

    companion object {
        lateinit var instance: BananaPromptApp
            private set
    }
}
