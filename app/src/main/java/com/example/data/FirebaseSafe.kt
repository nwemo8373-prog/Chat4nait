package com.example.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

private const val APP_CHECK_TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

/**
 * Dynamic resource lookup & safe Firebase readiness helpers so the project compiles
 * and runs cleanly on GitHub even when google-services.json is intentionally omitted.
 */
object FirebaseSafe {
    fun getStringByName(context: Context, name: String): String? {
        return try {
            val resId = context.resources.getIdentifier(name, "string", context.packageName)
            if (resId == 0) null else context.getString(resId).takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun getWebClientId(context: Context): String? = getStringByName(context, "default_web_client_id")

    fun getFirestoreDatabaseId(context: Context): String? = getStringByName(context, "firestore_database_id")

    fun getRecaptchaSiteKey(context: Context): String? = getStringByName(context, "recaptcha_site_key")

    fun isFirebaseAvailable(context: Context): Boolean {
        return try {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
                true
            } else {
                val init = FirebaseApp.initializeApp(appCtx)
                if (init != null && FirebaseApp.getApps(appCtx).isNotEmpty()) {
                    true
                } else {
                    val options = com.google.firebase.FirebaseOptions.fromResource(appCtx)
                    if (options != null) {
                        FirebaseApp.initializeApp(appCtx, options)
                        FirebaseApp.getApps(appCtx).isNotEmpty()
                    } else {
                        Log.e("FirebaseSafe", "FirebaseOptions.fromResource returned null; google-services.json resources missing in APK.")
                        false
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("FirebaseSafe", "Firebase initialization failed", e)
            false
        }
    }

    fun authOrNull(context: Context): FirebaseAuth? {
        return if (isFirebaseAvailable(context)) {
            try {
                FirebaseAuth.getInstance()
            } catch (e: Exception) {
                Log.e("FirebaseSafe", "Failed to acquire FirebaseAuth instance", e)
                null
            }
        } else {
            null
        }
    }

    fun firestoreOrNull(context: Context): FirebaseFirestore? {
        if (!isFirebaseAvailable(context)) return null
        val dbId = getFirestoreDatabaseId(context.applicationContext) ?: return null
        return try {
            FirebaseFirestore.getInstance(dbId)
        } catch (e: Exception) {
            Log.e("FirebaseSafe", "Failed to acquire Firestore instance for $dbId", e)
            null
        }
    }
}

/**
 * Configures Firebase App Check before Compose UI or any Firebase AI Logic call.
 * Debug writes use synchronous commit() so the debug token is visible immediately.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (!FirebaseSafe.isFirebaseAvailable(context)) {
            Log.w(APP_CHECK_TAG, "Firebase not configured; skipping App Check initialization.")
            return
        }
        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit().putString(DEBUG_SECRET_KEY, debugToken).commit()
                Log.d(APP_CHECK_TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(APP_CHECK_TAG, "No debug token found in Intent extra.")
            }
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(APP_CHECK_TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKey = FirebaseSafe.getRecaptchaSiteKey(context)
            if (!siteKey.isNullOrBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.d(APP_CHECK_TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(APP_CHECK_TAG, "recaptcha_site_key string resource not found or blank.")
            }
        }
    } catch (e: Exception) {
        Log.e(APP_CHECK_TAG, "Failed to initialize Firebase App Check", e)
    }
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseApp.getInstance()
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
