package com.distractionapps.checkin

import android.Manifest
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.distractionapps.checkin.data.remote.GOOGLE_REDIRECT
import com.distractionapps.checkin.data.repository.AuthRepository
import com.distractionapps.checkin.data.sync.SyncEngine
import javax.inject.Inject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.content.ContextCompat
import com.distractionapps.checkin.ui.common.InitialSyncBanner
import com.distractionapps.checkin.ui.common.StartupSplash
import com.distractionapps.checkin.ui.common.topSafeArea
import com.distractionapps.checkin.ui.navigation.CheckinNavHost
import com.distractionapps.checkin.ui.theme.CheckinTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var syncEngine: SyncEngine

    private val requestNotificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val launchedFromHome = savedInstanceState == null &&
            intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
        val systemSplashFinished = CompletableDeferred<Unit>()
        if (launchedFromHome && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splash ->
                splash.remove()
                systemSplashFinished.complete(Unit)
            }
        } else {
            systemSplashFinished.complete(Unit)
        }
        handleAuthRedirect(intent)
        setContent {
            CheckinTheme {
                var showSplash by remember { mutableStateOf(launchedFromHome) }
                var startSplash by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    if (launchedFromHome) {
                        // Some launches have no starting window and therefore no exit callback.
                        withTimeoutOrNull(200) { systemSplashFinished.await() }
                        startSplash = true
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    Box(if (showSplash) Modifier.clearAndSetSemantics {} else Modifier) {
                        CheckinNavHost()
                        InitialSyncBanner(modifier = Modifier.align(Alignment.TopCenter).topSafeArea())
                    }
                    if (showSplash) {
                        StartupSplash(startSplash) { showSplash = false }
                    }
                }
                LaunchedEffect(showSplash) {
                    if (!showSplash) requestNotificationsIfNeeded()
                }
            }
        }
    }

    private fun requestNotificationsIfNeeded() {
        // Sin este permiso Android 13+ bloquea las notificaciones, incluidas las alarmas.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuthRedirect(intent)
    }

    /** La vuelta de Google desde el navegador: guarda la sesión y sincroniza como tras un login normal. */
    private fun handleAuthRedirect(intent: Intent?) {
        val url = intent?.dataString ?: return
        if (!url.startsWith(GOOGLE_REDIRECT)) return
        intent.data = null
        lifecycleScope.launch {
            runCatching { authRepository.completeOAuthRedirect(url) }
                .onSuccess { signedIn -> if (signedIn) syncEngine.runSync() }
                .onFailure { Toast.makeText(this@MainActivity, it.message ?: "No se pudo iniciar sesión con Google", Toast.LENGTH_LONG).show() }
        }
    }
}
