package com.d3nver.rage.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity

/**
 * Fingerprint / face unlock, with your phone's PIN, pattern or password as the fallback.
 * Create it in onCreate (BiometricPrompt has to be registered early).
 */
class AppLock(private val activity: FragmentActivity) {

    private val authenticators = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
    private var onSuccess: () -> Unit = {}
    private var onError: (String) -> Unit = {}

    private val prompt = BiometricPrompt(
        activity,
        activity.mainExecutor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString.toString())
            }
        },
    )

    /** True when the phone has a screen lock (PIN, pattern, password or biometrics). */
    fun isAvailable(): Boolean =
        BiometricManager.from(activity).canAuthenticate(authenticators) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun authenticate(onSuccess: () -> Unit, onError: (String) -> Unit) {
        this.onSuccess = onSuccess
        this.onError = onError
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Rage")
            .setSubtitle("Fingerprint, face or your phone PIN")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}
