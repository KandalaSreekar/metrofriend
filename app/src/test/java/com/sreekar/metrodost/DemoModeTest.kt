package com.sreekar.metrodost

import com.sreekar.metrodost.data.DemoAuthRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DemoModeTest {
    @Test
    fun demoAuthSignsInAndOut() = runBlocking {
        val auth = DemoAuthRepository(signInDelayMillis = 0)
        assertNull(auth.observeUser().first())

        auth.signInAsDemoUser()
        assertEquals(DemoAuthRepository.DEMO_USER, auth.observeUser().first())
        assertEquals(DemoAuthRepository.DEMO_USER.uid, auth.currentUserId())

        auth.signOut()
        assertNull(auth.currentUserId())
    }
}
