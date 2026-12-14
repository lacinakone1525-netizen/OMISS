package com.example.ui.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebAppScreen(
    modifier: Modifier = Modifier,
    includeSystemBarsPadding: Boolean = true,
    initialUrl: String = WebAppUiState.HOME_URL,
    initialTitle: String = "OMISSI Web",
    isPortalMode: Boolean = false,
    onExitToMemory: (() -> Unit)? = null,
    viewModel: WebAppViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(initialUrl, initialTitle, isPortalMode) {
        viewModel.openTargetUrl(initialUrl, initialTitle, isPortalMode)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        pendingFileCallback?.onReceiveValue(uris.toTypedArray())
        pendingFileCallback = null
    }

    BackHandler(enabled = uiState.canGoBack || uiState.isFullscreen) {
        when {
            uiState.canGoBack -> webViewRef?.goBack()
            uiState.isFullscreen -> viewModel.exitFullscreen()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            webViewRef = null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (includeSystemBarsPadding) Modifier.statusBarsPadding() else Modifier),
            ) {
                if (uiState.isPortalMode && !uiState.isFullscreen) {
                    Surface(
                        tonalElevation = 4.dp,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = uiState.pageTitle.ifBlank { initialTitle },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (onExitToMemory != null) {
                                TextButton(onClick = onExitToMemory) {
                                    Text("Cloud OMISSI")
                                }
                            }
                            IconButton(
                                onClick = { openExternalUri(context, Uri.parse(uiState.currentUrl)) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = stringResource(R.string.action_open_browser),
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = uiState.isLoading) {
                    LinearProgressIndicator(
                        progress = { (uiState.progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .testTag("web_progress_bar"),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }

                val isTargetAligned = uiState.homeUrl == initialUrl && uiState.isPortalMode == isPortalMode

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (isTargetAligned && uiState.loadState !is WebViewLoadState.Error) {
                        key(uiState.webViewGeneration) {
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("main_webview"),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                        )
                                        if (uiState.useSoftwareRendering || isEmulatorEnvironment()) {
                                            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                                        }
                                        settings.apply {
                                            javaScriptEnabled = true
                                            domStorageEnabled = true
                                            cacheMode = WebSettings.LOAD_DEFAULT
                                            loadsImagesAutomatically = true
                                            useWideViewPort = true
                                            loadWithOverviewMode = true
                                            setSupportZoom(true)
                                            builtInZoomControls = true
                                            displayZoomControls = false
                                            setSupportMultipleWindows(false)
                                            javaScriptCanOpenWindowsAutomatically = false
                                            allowFileAccess = false
                                            allowContentAccess = false
                                            mediaPlaybackRequiresUserGesture = true
                                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                safeBrowsingEnabled = false
                                            }
                                        }
                                        val webView = this
                                        CookieManager.getInstance().apply {
                                            setAcceptCookie(true)
                                            setAcceptThirdPartyCookies(webView, true)
                                        }
                                        webViewClient = object : WebViewClient() {
                                            override fun shouldInterceptRequest(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                            ): WebResourceResponse? {
                                                val host = request?.url?.host?.lowercase().orEmpty()
                                                if (host == "use1-turn.fpjs.io" || host.endsWith("-turn.fpjs.io")) {
                                                    return WebResourceResponse(
                                                        "text/plain",
                                                        "utf-8",
                                                        ByteArrayInputStream(ByteArray(0)),
                                                    )
                                                }
                                                return super.shouldInterceptRequest(view, request)
                                            }

                                            override fun shouldOverrideUrlLoading(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                            ): Boolean {
                                                val targetUri = request?.url ?: return false
                                                val scheme = targetUri.scheme?.lowercase().orEmpty()
                                                val host = targetUri.host?.lowercase().orEmpty()
                                                val allowInWebView = (scheme == "https" || scheme == "http") && (
                                                    host == WebAppUiState.ALLOWED_HOST ||
                                                        host.endsWith(".netlify.app") ||
                                                        (uiState.isPortalMode && scheme == "https")
                                                    )
                                                if (allowInWebView) {
                                                    return false
                                                }
                                                openExternalUri(ctx, targetUri)
                                                return true
                                            }

                                            override fun onPageStarted(
                                                view: WebView?,
                                                url: String?,
                                                favicon: Bitmap?,
                                            ) {
                                                viewModel.onPageStarted(
                                                    url = url,
                                                    canGoBack = view?.canGoBack() ?: false,
                                                    canGoForward = view?.canGoForward() ?: false,
                                                )
                                            }

                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                viewModel.onPageFinished(
                                                    url = url,
                                                    canGoBack = view?.canGoBack() ?: false,
                                                    canGoForward = view?.canGoForward() ?: false,
                                                )
                                            }

                                            override fun onReceivedError(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                                error: WebResourceError?,
                                            ) {
                                                if (request?.isForMainFrame == true) {
                                                    viewModel.onMainFrameError(
                                                        description = error?.description?.toString(),
                                                        failingUrl = request.url?.toString(),
                                                    )
                                                }
                                            }

                                            override fun onRenderProcessGone(
                                                view: WebView?,
                                                detail: RenderProcessGoneDetail?,
                                            ): Boolean {
                                                if (view != null && view.tag != "destroyed") {
                                                    view.tag = "destroyed"
                                                    view.stopLoading()
                                                    (view.parent as? ViewGroup)?.removeView(view)
                                                    view.removeAllViews()
                                                    view.destroy()
                                                }
                                                if (webViewRef == view) {
                                                    webViewRef = null
                                                }
                                                viewModel.onRenderProcessGone()
                                                return true
                                            }
                                        }
                                        webChromeClient = object : WebChromeClient() {
                                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                                viewModel.onProgressChanged(newProgress)
                                            }

                                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                                viewModel.onTitleReceived(title)
                                            }

                                            override fun onShowFileChooser(
                                                webView: WebView?,
                                                filePathCallback: ValueCallback<Array<Uri>>?,
                                                fileChooserParams: FileChooserParams?,
                                            ): Boolean {
                                                pendingFileCallback?.onReceiveValue(null)
                                                pendingFileCallback = filePathCallback
                                                val acceptTypes = fileChooserParams?.acceptTypes
                                                    ?.filter { it.isNotBlank() }
                                                    ?.toTypedArray()
                                                    ?.takeIf { it.isNotEmpty() }
                                                    ?: arrayOf("*/*")
                                                return try {
                                                    filePickerLauncher.launch(acceptTypes)
                                                    true
                                                } catch (_: ActivityNotFoundException) {
                                                    pendingFileCallback?.onReceiveValue(null)
                                                    pendingFileCallback = null
                                                    false
                                                }
                                            }
                                        }
                                        webViewRef = this
                                        loadUrl(uiState.currentUrl)
                                    }
                                },
                                update = { view ->
                                    if (view.tag != "destroyed") {
                                        webViewRef = view
                                    }
                                },
                                onRelease = { view ->
                                    if (webViewRef == view) {
                                        webViewRef = null
                                    }
                                    val alreadyDestroyed = view.tag == "destroyed"
                                    if (!alreadyDestroyed) {
                                        view.stopLoading()
                                    }
                                    (view.parent as? ViewGroup)?.removeView(view)
                                    view.removeAllViews()
                                    if (!alreadyDestroyed) {
                                        view.tag = "destroyed"
                                        view.destroy()
                                    }
                                },
                            )
                        }
                    }

                    val currentLoadState = uiState.loadState
                    if (currentLoadState is WebViewLoadState.Error) {
                        OfflineErrorOverlay(
                            errorDetail = currentLoadState.message,
                            failingUrl = currentLoadState.failingUrl,
                            onRetry = {
                                viewModel.onRetryRequested()
                            },
                            onOpenInBrowser = {
                                openExternalUri(context, Uri.parse(currentLoadState.failingUrl))
                            },
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.loadState is WebViewLoadState.LoadingInitial && uiState.progress < 85,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        InitialLoadingOverlay(
                            progress = uiState.progress,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !uiState.isFullscreen,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (includeSystemBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        FloatingControlBar(
                            canGoBack = uiState.canGoBack,
                            canGoForward = uiState.canGoForward,
                            menuExpanded = menuExpanded,
                            onBack = { webViewRef?.goBack() },
                            onForward = { webViewRef?.goForward() },
                            onHome = {
                                viewModel.onRetryRequested()
                                webViewRef?.loadUrl(uiState.homeUrl)
                            },
                            onReload = {
                                viewModel.onRetryRequested()
                                webViewRef?.reload()
                            },
                            onShare = {
                                shareUrl(context, uiState.currentUrl, uiState.pageTitle)
                            },
                            onToggleMenu = { menuExpanded = !menuExpanded },
                            onDismissMenu = { menuExpanded = false },
                            onOpenInBrowser = {
                                menuExpanded = false
                                openExternalUri(context, Uri.parse(uiState.currentUrl))
                            },
                            onToggleFullscreen = {
                                menuExpanded = false
                                viewModel.toggleFullscreen()
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.isFullscreen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .then(if (includeSystemBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                    .padding(16.dp),
            ) {
                FilledTonalIconButton(
                    onClick = { viewModel.exitFullscreen() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("show_controls_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = stringResource(R.string.immersive_hint_exit),
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingControlBar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    menuExpanded: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit,
    onShare: () -> Unit,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onToggleFullscreen: () -> Unit,
) {
    Surface(
        modifier = Modifier.widthIn(max = 460.dp),
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                enabled = canGoBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("nav_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }

            IconButton(
                onClick = onForward,
                enabled = canGoForward,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("nav_forward_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = stringResource(R.string.action_forward),
                )
            }

            FilledTonalIconButton(
                onClick = onHome,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("nav_home_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.action_home),
                )
            }

            IconButton(
                onClick = onReload,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("nav_reload_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_reload),
                )
            }

            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("nav_share_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.action_share),
                )
            }

            Box {
                IconButton(
                    onClick = onToggleMenu,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nav_more_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_toggle_fullscreen),
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = onDismissMenu,
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_toggle_fullscreen)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = null,
                            )
                        },
                        onClick = onToggleFullscreen,
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_open_browser)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.OpenInBrowser,
                                contentDescription = null,
                            )
                        },
                        onClick = onOpenInBrowser,
                    )
                }
            }
        }
    }
}

@Composable
private fun InitialLoadingOverlay(progress: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_brand_emblem_1796906338216),
                contentDescription = stringResource(R.string.cd_brand_emblem),
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Text(
                text = stringResource(R.string.loading_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.08f, 1f) },
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

@Composable
private fun OfflineErrorOverlay(
    errorDetail: String,
    failingUrl: String,
    onRetry: () -> Unit,
    onOpenInBrowser: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_offline_state_1796906336501),
                contentDescription = stringResource(R.string.cd_offline_illustration),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop,
            )

            Text(
                text = stringResource(R.string.offline_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.offline_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    text = "$errorDetail • $failingUrl",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("retry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(R.string.action_retry))
                }

                FilledTonalIconButton(
                    onClick = onOpenInBrowser,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("error_open_browser_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = stringResource(R.string.action_open_browser),
                    )
                }
            }
        }
    }
}

private fun openExternalUri(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            context.getString(R.string.error_no_browser),
            Toast.LENGTH_SHORT,
        ).show()
    }
}

private fun shareUrl(context: Context, url: String, title: String) {
    val shareText = if (title.isNotBlank()) "$title\n$url" else url
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooser = Intent.createChooser(intent, context.getString(R.string.share_chooser_title))
    context.startActivity(chooser)
}

private fun isEmulatorEnvironment(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val model = Build.MODEL.lowercase()
    val product = Build.PRODUCT.lowercase()
    return fingerprint.contains("generic") ||
        fingerprint.contains("emulator") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        model.contains("emulator") ||
        model.contains("android sdk") ||
        product.contains("sdk") ||
        product.contains("emulator")
}
