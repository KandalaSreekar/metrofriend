package com.sreekar.metrodost

import android.app.Application
import com.google.firebase.FirebaseApp
import com.sreekar.metrodost.bubble.StationBubble
import com.sreekar.metrodost.data.AuthRepository
import com.sreekar.metrodost.data.DemoAuthRepository
import com.sreekar.metrodost.data.FirebaseAuthRepository
import com.sreekar.metrodost.data.FirestoreItemRepository
import com.sreekar.metrodost.data.InMemoryItemRepository
import com.sreekar.metrodost.data.ItemRepository
import com.sreekar.metrodost.data.SetupRepository
import com.sreekar.metrodost.data.ThemeRepository

/** Manual dependency container. Swap implementations here (e.g. Firestore -> Neon) without touching the UI. */
class App : Application() {
    lateinit var themeRepository: ThemeRepository
        private set
    lateinit var setupRepository: SetupRepository
        private set
    lateinit var stationBubble: StationBubble
        private set

    /** Null only in a release build made without app/google-services.json. */
    var authRepository: AuthRepository? = null
        private set
    var itemRepository: ItemRepository? = null
        private set

    override fun onCreate() {
        super.onCreate()
        themeRepository = ThemeRepository(this)
        setupRepository = SetupRepository(this)
        stationBubble = StationBubble(this) { themeRepository.mode.value }
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            val auth = FirebaseAuthRepository(this)
            authRepository = auth
            itemRepository = FirestoreItemRepository(auth)
        } else if (BuildConfig.DEBUG) {
            authRepository = DemoAuthRepository()
            itemRepository = InMemoryItemRepository.withSampleItems()
        }
    }
}
