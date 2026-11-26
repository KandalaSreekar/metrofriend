package com.sreekar.metrodost

import com.sreekar.metrodost.data.DemoAuthRepository
import com.sreekar.metrodost.data.InMemoryItemRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun inMemoryItemsSupportAddUpdateDelete() = runBlocking {
        val repo = InMemoryItemRepository()
        repo.add("Ameerpet to HITEC City")
        val added = repo.observeItems().first().single()
        assertEquals("Ameerpet to HITEC City", added.title)

        repo.update(added.copy(done = true))
        assertTrue(repo.observeItems().first().single().done)

        repo.delete(added.id)
        assertTrue(repo.observeItems().first().isEmpty())
    }
}
