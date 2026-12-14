package com.example.ui.web

sealed interface WebViewLoadState {
    data object LoadingInitial : WebViewLoadState
    data object Ready : WebViewLoadState
    data class Error(val message: String, val failingUrl: String) : WebViewLoadState
}

data class WebAppUiState(
    val homeUrl: String = HOME_URL,
    val currentUrl: String = HOME_URL,
    val pageTitle: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = true,
    val loadState: WebViewLoadState = WebViewLoadState.LoadingInitial,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isFullscreen: Boolean = false,
    val isPortalMode: Boolean = false,
    val webViewGeneration: Int = 0,
    val renderRecoveryAttempts: Int = 0,
    val useSoftwareRendering: Boolean = false,
) {
    companion object {
        const val HOME_URL = "https://funny-basbousa-07e6fd.netlify.app/"
        const val ALLOWED_HOST = "funny-basbousa-07e6fd.netlify.app"
    }
}
