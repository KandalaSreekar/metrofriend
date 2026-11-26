package com.sreekar.metrodost.data

import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class DemoAuthRepository(private val signInDelayMillis: Long = 800) : AuthRepository {
    private val user = MutableStateFlow<UserInfo?>(null)

    override fun currentUserId(): String? = user.value?.uid

    override fun observeUser(): Flow<UserInfo?> = user.asStateFlow()

    override suspend fun signInWithGoogle(activityContext: Context) = signInAsDemoUser()

    suspend fun signInAsDemoUser() {
        delay(signInDelayMillis)
        user.value = DEMO_USER
    }

    override suspend fun signOut() {
        user.value = null
    }

    companion object {
        val DEMO_USER = UserInfo(uid = "demo-user", name = "Demo Rider", email = "demo@metrodost.app")
    }
}
