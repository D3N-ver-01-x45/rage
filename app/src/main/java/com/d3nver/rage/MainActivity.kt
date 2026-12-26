package com.d3nver.rage

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.d3nver.rage.security.AppLock
import com.d3nver.rage.ui.RageRoot
import com.d3nver.rage.ui.screens.LockScreen
import com.d3nver.rage.ui.theme.RageTheme

/**
 * The only screen holder. Shows the lock screen until you pass the
 * fingerprint / face / PIN check, and locks again whenever you leave the app.
 */
class MainActivity : FragmentActivity() {

    private lateinit var appLock: AppLock
    private var authInProgress = false
    private var lockMessage by mutableStateOf<String?>(null)
    private var noScreenLock by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        appLock = AppLock(this)

        setContent {
            RageTheme {
                Box(Modifier.fillMaxSize()) {
                    if (Session.unlocked) RageRoot()
                    // locking covers the app at once; unlocking lets the guard step aside
                    AnimatedVisibility(
                        visible = !Session.unlocked,
                        enter = EnterTransition.None,
                        exit = slideOutHorizontally(tween(320)) { it } + fadeOut(tween(320)),
                    ) {
                        LockScreen(
                            message = lockMessage,
                            noScreenLock = noScreenLock,
                            onUnlock = ::unlock,
                            onContinueWithoutLock = { Session.unlocked = true },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!Session.unlocked && !authInProgress) unlock()
    }

    override fun onStop() {
        super.onStop()
        // Leaving the app (home button, app switcher, screen off) locks it again.
        if (!isChangingConfigurations && !authInProgress) Session.unlocked = false
    }

    private fun unlock() {
        noScreenLock = !appLock.isAvailable()
        if (noScreenLock) {
            lockMessage = "Your phone has no screen lock. Set a PIN or fingerprint in Settings to protect Rage."
            return
        }
        authInProgress = true
        appLock.authenticate(
            onSuccess = {
                authInProgress = false
                lockMessage = null
                Session.unlocked = true
            },
            onError = { msg ->
                authInProgress = false
                lockMessage = msg
            },
        )
    }
}
