package com.myai
import android.app.Application
import com.google.firebase.FirebaseApp
import com.myai.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MyAiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MyAiApp)
            modules(appModule)
        }
        // Initialize Firebase
        FirebaseApp.initializeApp(this)
    }
}
