package eti.lucasgomes.makalu.ui

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.datastore.core.DataStore
import androidx.lifecycle.lifecycleScope
import eti.lucasgomes.makalu.shared.navigation.Destination
import eti.lucasgomes.makalu.shared.navigation.Navigator
import eti.lucasgomes.makalu.shared.settings.Settings
import eti.lucasgomes.makalu.shared.tracking.OrderTrackingLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val dataStore by inject<DataStore<Settings>>()
    private val navigator by inject<Navigator>()
    private val orderTracking by inject<OrderTrackingLauncher>()
    private val hasAccessToken = MutableStateFlow<Boolean?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate() so the starting theme is swapped for Theme.Makalu.
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // A recreated activity (e.g. rotation) shows no splash, so don't hold it for the intro.
        keepSplashScreenUntilReady(splashScreen, playIntro = savedInstanceState == null)
        loadInitialData()
        openOrderFrom(intent)
        enableEdgeToEdge()
        setContent {
            val hasAccessToken by hasAccessToken.collectAsState()
            hasAccessToken?.let { MainComposable(it) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openOrderFrom(intent)
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            if (hasAccessToken.filterNotNull().first()) orderTracking.onAppOpened()
        }
    }

    private fun openOrderFrom(intent: Intent?) {
        val orderId = intent
            ?.getLongExtra(OrderTrackingLauncher.EXTRA_ORDER_ID, NO_ORDER)
            ?.takeIf { it != NO_ORDER }
            ?: return
        intent.removeExtra(OrderTrackingLauncher.EXTRA_ORDER_ID)
        lifecycleScope.launch {
            if (hasAccessToken.filterNotNull().first()) {
                navigator.navigate(Destination.Screen.OderDetail(orderId))
            }
        }
    }

    private fun loadInitialData() {
        lifecycleScope.launch {
            // Always resolves to a non-null value, otherwise the splash screen never leaves.
            hasAccessToken.value = runCatching {
                dataStore.data.first().accessToken.isNullOrBlank().not()
            }.getOrDefault(false)
        }
    }

    private fun keepSplashScreenUntilReady(splashScreen: SplashScreen, playIntro: Boolean) {
        // Hold the splash until the initial data is loaded and the logo intro has played, so a
        // fast load never cuts the animation halfway. While held, the strip keeps looping.
        val introEndsAt = SystemClock.uptimeMillis() + if (playIntro) SPLASH_INTRO_MS else 0L
        splashScreen.setKeepOnScreenCondition {
            // Evaluated before every frame: keep it cheap.
            hasAccessToken.value == null || SystemClock.uptimeMillis() < introEndsAt
        }
        splashScreen.setOnExitAnimationListener { provider ->
            provider.view.animate()
                .alpha(0f)
                .setDuration(SPLASH_EXIT_MS)
                .withEndAction { provider.remove() }
                .start()
        }
    }

    private companion object {
        const val SPLASH_INTRO_MS = 800L // logo + wordmark intro in splash_animated.xml
        const val SPLASH_EXIT_MS = 250L
    }

    private companion object {
        const val NO_ORDER = -1L
    }
}
