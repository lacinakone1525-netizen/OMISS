package com.example

import com.example.ui.web.WebAppViewModel
import com.example.ui.web.WebViewLoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAppViewModelTest {

    @Test
    fun `first render process crash recreates webview with software rendering`() {
        val vm = WebAppViewModel()

        vm.onRenderProcessGone()

        val state = vm.uiState.value
        assertEquals(1, state.webViewGeneration)
        assertTrue(state.useSoftwareRendering)
        assertTrue(state.isLoading)
        assertEquals(WebViewLoadState.LoadingInitial, state.loadState)
    }

    @Test
    fun `repeated render process crash surfaces recoverable error and retry increments generation`() {
        val vm = WebAppViewModel()

        vm.onRenderProcessGone()
        vm.onRenderProcessGone()

        val errorState = vm.uiState.value
        assertFalse(errorState.isLoading)
        assertTrue(errorState.loadState is WebViewLoadState.Error)

        vm.onRetryRequested()
        val retryState = vm.uiState.value
        assertEquals(2, retryState.webViewGeneration)
        assertTrue(retryState.isLoading)
        assertEquals(WebViewLoadState.LoadingInitial, retryState.loadState)
    }

    @Test
    fun `portal mode recovers on first render crash and re-opening errored portal retries`() {
        val vm = WebAppViewModel()

        vm.openTargetUrl("https://mega.nz", "MEGA", isPortalMode = true)
        assertEquals(1, vm.uiState.value.webViewGeneration)
        assertEquals(0, vm.uiState.value.renderRecoveryAttempts)

        // First crash in portal mode must recover automatically with software rendering
        vm.onRenderProcessGone()
        val recovered = vm.uiState.value
        assertEquals(2, recovered.webViewGeneration)
        assertEquals(1, recovered.renderRecoveryAttempts)
        assertTrue(recovered.useSoftwareRendering)
        assertTrue(recovered.isLoading)
        assertEquals(WebViewLoadState.LoadingInitial, recovered.loadState)

        // Second crash surfaces error; re-opening the same portal resets out of error
        vm.onRenderProcessGone()
        assertTrue(vm.uiState.value.loadState is WebViewLoadState.Error)

        vm.openTargetUrl("https://mega.nz", "MEGA", isPortalMode = true)
        val reopened = vm.uiState.value
        assertEquals(0, reopened.renderRecoveryAttempts)
        assertTrue(reopened.isLoading)
        assertEquals(WebViewLoadState.LoadingInitial, reopened.loadState)
    }
}
