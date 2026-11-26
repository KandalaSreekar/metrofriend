package com.sreekar.metrodost.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

data class UserInfo(val uid: String, val name: String?, val email: String?)

interface AuthRepository {
    fun currentUserId(): String?
    fun observeUser(): Flow<UserInfo?>
    suspend fun signInWithGoogle(activityContext: Context)
    suspend fun signOut()
}
