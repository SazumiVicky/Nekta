package com.sazumi.nekta

import android.app.Application
import com.sazumi.nekta.data.NektaStore

class NektaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NektaStore.start(this)
    }
}
