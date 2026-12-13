package com.d3nver.rage

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
                if (Session.unlocked) {
                    RageRoot(onLock = { Session.unlocked = false })
                } else {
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
