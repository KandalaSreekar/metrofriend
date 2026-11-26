package com.sreekar.locationtracker

import android.app.Application
import com.google.firebase.FirebaseApp
import com.sreekar.locationtracker.data.AuthRepository
import com.sreekar.locationtracker.data.FirestoreItemRepository
import com.sreekar.locationtracker.data.ItemRepository
import com.sreekar.locationtracker.data.ThemeRepository

/** Manual dependency container. Swap implementations here (e.g. Firestore -> Neon) without touching the UI. */
class App : Application() {
    lateinit var themeRepository: ThemeRepository
        private set

    /** Null when app/google-services.json was missing at build time. */
    var authRepository: AuthRepository? = null
        private set
    var itemRepository: ItemRepository? = null
        private set

    override fun onCreate() {
        super.onCreate()
        themeRepository = ThemeRepository(this)
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            val auth = AuthRepository(this)
            authRepository = auth
            itemRepository = FirestoreItemRepository(auth)
        }
    }
}
