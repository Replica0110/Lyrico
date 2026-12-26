package com.lonx.lyrico.ui.update

import com.lonx.lyrico.R
import com.lonx.lyrico.data.network.DirectNetworkUnavailableException
import com.lonx.lyrico.data.update.UpdateCheckResult
import com.lonx.lyrico.data.update.UpdateRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePromptCoordinatorTest {
    @Test
    fun apiErrorProvidesTheStatusRequiredByTheMessage() = runBlocking {
        val coordinator = UpdatePromptCoordinator(this, object : UpdateRepository {
            override suspend fun checkForUpdate(owner: String, repo: String) =
                UpdateCheckResult.ApiError(503, "Unavailable")
        })
        val result = async(start = CoroutineStart.UNDISPATCHED) { coordinator.effect.first() }
        coordinator.checkForUpdate()
        assertEquals(UpdatePromptEffect(R.string.update_api_error, listOf(503)), result.await())
    }

    @Test
    fun unavailableDirectNetworkExplainsVpnPermission() = runBlocking {
        val coordinator = UpdatePromptCoordinator(this, object : UpdateRepository {
            override suspend fun checkForUpdate(owner: String, repo: String) =
                UpdateCheckResult.NetworkError(DirectNetworkUnavailableException())
        })
        val result = async(start = CoroutineStart.UNDISPATCHED) { coordinator.effect.first() }
        coordinator.checkForUpdate()
        assertEquals(R.string.update_direct_unavailable, result.await().messageRes)
    }

    @Test
    fun waitingForNetworkSaveDeduplicatesChecksAndSkipsFailedOrCancelledSaves() = runBlocking {
        var checks = 0
        val coordinator = UpdatePromptCoordinator(this, object : UpdateRepository {
            override suspend fun checkForUpdate(owner: String, repo: String): UpdateCheckResult {
                checks++
                return UpdateCheckResult.NoUpdateAvailable
            }
        })
        val saved = CompletableDeferred<Boolean>()
        coordinator.checkForUpdate(saved)
        coordinator.checkForUpdate(saved)
        yield()
        assertTrue(coordinator.state.value.isChecking)
        assertEquals(0, checks)
        saved.complete(true)
        yield()
        assertEquals(1, checks)
        assertFalse(coordinator.state.value.isChecking)

        coordinator.checkForUpdate(CompletableDeferred(false))
        yield()
        assertEquals(1, checks)
        assertFalse(coordinator.state.value.isChecking)

        coordinator.checkForUpdate(CompletableDeferred<Boolean>().also { it.cancel() })
        yield()
        assertEquals(1, checks)
        assertFalse(coordinator.state.value.isChecking)

        coordinator.checkForUpdate()
        yield()
        assertEquals(2, checks)
    }
}
