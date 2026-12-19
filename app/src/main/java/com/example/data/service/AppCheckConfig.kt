package com.example.data.service

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

internal enum class AppCheckProviderMode {
    DEBUG_TOKEN,
    RECAPTCHA
}

internal fun resolveAppCheckMode(
    isDebugBuild: Boolean,
    intentDebugToken: String?,
    persistedDebugToken: String?,
    recaptchaSiteKey: String?
): AppCheckProviderMode {
    if (!isDebugBuild) {
        return AppCheckProviderMode.RECAPTCHA
    }
    if (!intentDebugToken.isNullOrEmpty() || !persistedDebugToken.isNullOrEmpty()) {
        return AppCheckProviderMode.DEBUG_TOKEN
    }
    return if (!recaptchaSiteKey.isNullOrBlank()) {
        AppCheckProviderMode.RECAPTCHA
    } else {
        AppCheckProviderMode.DEBUG_TOKEN
    }
}

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val siteKey = resolveRecaptchaSiteKey(context)
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val intentDebugToken = if (BuildConfig.DEBUG) {
            intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
        } else {
            null
        }

        if (BuildConfig.DEBUG && !intentDebugToken.isNullOrEmpty()) {
            // Synchronous commit ensures DebugAppCheckProviderFactory reads the secret immediately.
            prefs.edit()
                .putString(DEBUG_SECRET_KEY, intentDebugToken)
                .commit()
            Log.d(TAG, "App Check debug secret configured successfully.")
        }

        val persistedDebugToken = if (BuildConfig.DEBUG) {
            prefs.getString(DEBUG_SECRET_KEY, null)
        } else {
            null
        }

        when (
            resolveAppCheckMode(
                isDebugBuild = BuildConfig.DEBUG,
                intentDebugToken = intentDebugToken,
                persistedDebugToken = persistedDebugToken,
                recaptchaSiteKey = siteKey
            )
        ) {
            AppCheckProviderMode.DEBUG_TOKEN -> {
                if (intentDebugToken.isNullOrEmpty() && persistedDebugToken.isNullOrEmpty()) {
                    Log.w(TAG, "No debug token found in Intent extra or persisted prefs.")
                }
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }

            AppCheckProviderMode.RECAPTCHA -> {
                if (!siteKey.isNullOrBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key string resource not found or blank.")
                }
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
