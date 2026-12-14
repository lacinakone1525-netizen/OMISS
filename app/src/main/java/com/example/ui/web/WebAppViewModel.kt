package com.example.ui.web

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class WebAppViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(WebAppUiState())
    val uiState: StateFlow<WebAppUiState> = _uiState.asStateFlow()

    fun onPageStarted(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update { state ->
            state.copy(
                currentUrl = url ?: state.currentUrl,
                isLoading = true,
                loadState = if (state.loadState is WebViewLoadState.Error) {
                    WebViewLoadState.LoadingInitial
                } else {
                    state.loadState
                },
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun onProgressChanged(newProgress: Int) {
        _uiState.update { state ->
            val isStillLoading = newProgress < 100
            val nextLoadState = if (newProgress >= 85 && state.loadState is WebViewLoadState.LoadingInitial) {
                WebViewLoadState.Ready
            } else {
                state.loadState
            }
            state.copy(
                progress = newProgress.coerceIn(0, 100),
                isLoading = isStillLoading,
                loadState = nextLoadState,
            )
        }
    }

    fun onPageFinished(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update { state ->
            state.copy(
                currentUrl = url ?: state.currentUrl,
                progress = 100,
                isLoading = false,
                loadState = if (state.loadState is WebViewLoadState.Error) {
                    state.loadState
                } else {
                    WebViewLoadState.Ready
                },
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun onTitleReceived(title: String?) {
        val cleaned = title?.trim().orEmpty()
        if (cleaned.isNotEmpty() && cleaned != "about:blank") {
            _uiState.update { it.copy(pageTitle = cleaned) }
        }
    }

    fun onMainFrameError(description: String?, failingUrl: String?) {
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                progress = 0,
                loadState = WebViewLoadState.Error(
                    message = description?.takeIf { it.isNotBlank() } ?: "Connection error",
                    failingUrl = failingUrl ?: state.currentUrl,
                ),
            )
        }
    }

    fun onRenderProcessGone() {
        _uiState.update { state ->
            if (state.renderRecoveryAttempts < 1) {
                state.copy(
                    isLoading = true,
                    progress = 10,
                    loadState = WebViewLoadState.LoadingInitial,
                    webViewGeneration = state.webViewGeneration + 1,
                    renderRecoveryAttempts = state.renderRecoveryAttempts + 1,
                    useSoftwareRendering = true,
                )
            } else {
                state.copy(
                    isLoading = false,
                    progress = 0,
                    loadState = WebViewLoadState.Error(
                        message = "Moteur Web interrompu — ouvrez la page dans le navigateur",
                        failingUrl = state.currentUrl,
                    ),
                )
            }
        }
    }

    fun onRetryRequested() {
        _uiState.update { state ->
            val needsRecreate = state.loadState is WebViewLoadState.Error
            state.copy(
                isLoading = true,
                progress = 10,
                loadState = WebViewLoadState.LoadingInitial,
                renderRecoveryAttempts = 0,
                webViewGeneration = if (needsRecreate) state.webViewGeneration + 1 else state.webViewGeneration,
            )
        }
    }

    fun openTargetUrl(url: String, title: String, isPortalMode: Boolean) {
        val current = _uiState.value
        if (
            current.homeUrl == url &&
            current.isPortalMode == isPortalMode &&
            current.loadState !is WebViewLoadState.Error
        ) {
            return
        }
        _uiState.update { state ->
            state.copy(
                homeUrl = url,
                currentUrl = url,
                pageTitle = title,
                progress = 10,
                isLoading = true,
                loadState = WebViewLoadState.LoadingInitial,
                isPortalMode = isPortalMode,
                renderRecoveryAttempts = 0,
                webViewGeneration = state.webViewGeneration + 1,
            )
        }
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun exitFullscreen() {
        _uiState.update { it.copy(isFullscreen = false) }
    }
}
