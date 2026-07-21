package dev.lsy.vinylscrobbler

import android.app.Application
import android.content.Context
import dev.lsy.vinylscrobbler.di.ServiceLocator

class VinylScrobblerApp : Application() {

    lateinit var locator: ServiceLocator
        private set

    override fun onCreate() {
        super.onCreate()
        locator = ServiceLocator(this)
    }
}

val Context.appLocator: ServiceLocator
    get() = (applicationContext as VinylScrobblerApp).locator
