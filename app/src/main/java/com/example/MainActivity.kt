package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import android.os.StatFs
import com.example.cloud.EmbeddedOmissiHttpServer
import com.example.cloud.HttpSelfHostedCloudClient
import com.example.cloud.OmissiAuthScreen
import com.example.cloud.OmissiCloudRepository
import com.example.cloud.SharedPreferencesCustomServerStore
import com.example.cloud.attemptAutoSignIn
import com.example.cloud.authStateFlow
import com.example.cloud.signOutUser
import com.example.antitheft.AndroidAntiTheftLocationProvider
import com.example.antitheft.SharedPreferencesAntiTheftStore
import java.io.File
import com.example.device.AndroidDeviceHardwareBridge
import com.example.shop.SharedPreferencesShopStore
import com.example.ui.phone.PhoneRootScreen
import com.example.ui.phone.PhoneViewModel
import com.example.ui.phone.SharedPreferencesPinStore
import com.example.ui.phone.SharedPreferencesVirtualAppStore
import com.example.ui.theme.BasbousaWebTheme
import com.example.web.SharedPreferencesSiteStore
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            OmissiAppContent()
        }

        window.decorView.post {
            hideSystemBarsImmersive()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsImmersive()
        }
    }

    private fun hideSystemBarsImmersive() {
        WindowCompat.getInsetsController(window, window.decorView)
            .hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun OmissiAppContent() {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty() ||
            runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
    }
    if (!isFirebaseReady) {
        val localViewModel: PhoneViewModel = viewModel(
            key = "omissi_local_no_firebase",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    PhoneViewModel(
                        localPinStore = SharedPreferencesPinStore(app, scopeKey = "local"),
                        hardwareBridge = AndroidDeviceHardwareBridge(app),
                        localVirtualAppStore = SharedPreferencesVirtualAppStore(app, scopeKey = "local"),
                        customServerStore = SharedPreferencesCustomServerStore(app, scopeKey = "local"),
                        selfHostedClient = HttpSelfHostedCloudClient(),
                        embeddedServerController = createEmbeddedServer(app, scopeKey = "local"),
                        localShopStore = SharedPreferencesShopStore(app, scopeKey = "local"),
                        localSiteStore = SharedPreferencesSiteStore(app, scopeKey = "local"),
                        localAntiTheftStore = SharedPreferencesAntiTheftStore(app, scopeKey = "local"),
                        locationProvider = AndroidAntiTheftLocationProvider(app),
                    )
                }
            },
        )
        val uiState by localViewModel.uiState.collectAsStateWithLifecycle()
        BasbousaWebTheme(darkTheme = uiState.isDarkTheme) {
            PhoneRootScreen(
                uiState = uiState,
                viewModel = localViewModel,
                onSignOut = {},
            )
        }
        return
    }

    val auth: FirebaseAuth = remember { Firebase.auth }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        LaunchedEffect(Unit) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope,
            )
        }
        BasbousaWebTheme(darkTheme = true) {
            OmissiAuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            val phoneViewModel: PhoneViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        PhoneViewModel(
                            cloudRepository = OmissiCloudRepository(db, auth),
                            currentUserId = user.uid,
                            currentUserEmail = user.email,
                            currentUserDisplayName = user.displayName,
                            localPinStore = SharedPreferencesPinStore(app, scopeKey = "user_${user.uid}"),
                            hardwareBridge = AndroidDeviceHardwareBridge(app),
                            localVirtualAppStore = SharedPreferencesVirtualAppStore(app, scopeKey = "user_${user.uid}"),
                            customServerStore = SharedPreferencesCustomServerStore(app, scopeKey = "user_${user.uid}"),
                            selfHostedClient = HttpSelfHostedCloudClient(),
                            embeddedServerController = createEmbeddedServer(app, scopeKey = "user_${user.uid}"),
                            localShopStore = SharedPreferencesShopStore(app, scopeKey = "user_${user.uid}"),
                            localSiteStore = SharedPreferencesSiteStore(app, scopeKey = "user_${user.uid}"),
                            localAntiTheftStore = SharedPreferencesAntiTheftStore(app, scopeKey = "user_${user.uid}"),
                            locationProvider = AndroidAntiTheftLocationProvider(app),
                        )
                    }
                },
            )
            val uiState by phoneViewModel.uiState.collectAsStateWithLifecycle()
            BasbousaWebTheme(darkTheme = uiState.isDarkTheme) {
                PhoneRootScreen(
                    uiState = uiState,
                    viewModel = phoneViewModel,
                    onSignOut = {
                        signOutUser(credentialManager = credentialManager, scope = scope)
                    },
                )
            }
        }
    }
}

private fun createEmbeddedServer(app: android.content.Context, scopeKey: String): EmbeddedOmissiHttpServer {
    val safeScope = scopeKey.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val internalDir = File(app.filesDir, "omissi_embedded_server/$safeScope")
    val externalCandidates = runCatching {
        app.getExternalFilesDirs(null)
            .drop(1)
            .filterNotNull()
            .filter { it.exists() || it.mkdirs() }
    }.getOrDefault(emptyList())

    val internalTotal = runCatching { StatFs(app.filesDir.absolutePath).totalBytes }
        .getOrElse { app.filesDir.totalSpace }
    val bestExternal = externalCandidates.maxByOrNull { dir ->
        runCatching { StatFs(dir.absolutePath).totalBytes }.getOrDefault(0L)
    }
    val bestExternalTotal = bestExternal?.let {
        runCatching { StatFs(it.absolutePath).totalBytes }.getOrDefault(0L)
    } ?: 0L

    val useExternal = bestExternal != null && bestExternalTotal > internalTotal
    val targetRoot = if (useExternal) {
        File(bestExternal, "omissi_embedded_server/$safeScope")
    } else {
        internalDir
    }
    val fallbackRoot = targetRoot.parentFile ?: app.filesDir

    return EmbeddedOmissiHttpServer(
        rootDir = targetRoot,
        totalCapacityProvider = {
            runCatching {
                val dir = if (targetRoot.exists() || targetRoot.mkdirs()) targetRoot else fallbackRoot
                StatFs(dir.absolutePath).totalBytes
            }.getOrElse { targetRoot.totalSpace }
        },
        serverLabel = if (useExternal) {
            "Serveur Local OMISSI (Stockage Externe)"
        } else {
            "Serveur Local OMISSI (Téléphone)"
        },
    )
}
