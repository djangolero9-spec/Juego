package com.example.net

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Credential Manager Google Sign-In helper strictly scoped to online multiplayer rooms.
 * Solo and Wi-Fi LAN modes remain available without signing in.
 */
object GoogleAuthHelper {
    private const val TAG = "Auth"

    @Suppress("DEPRECATION")
    fun getSigningSha1(context: Context): String? {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return null
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Could not read signing SHA-1: ${e.message}")
            null
        }
    }

    private fun buildConfigHint(context: Context, rawDetail: String): String {
        val sha1 = getSigningSha1(context)
        val shaLine = if (sha1 != null) "\nSHA-1 de esta app: $sha1" else ""
        return "Google rechazó el inicio de sesión ($rawDetail). Verifica que la huella SHA-1 esté registrada en Firebase Console y que el proveedor Google esté activo.$shaLine"
    }

    private fun isLikelyConfigError(message: String): Boolean {
        val m = message.lowercase()
        return m.contains("28444") ||
            m.contains("developer console") ||
            m.contains("developer_error") ||
            m.contains("misconfigured") ||
            m.contains("oauth") ||
            m.contains("sha") ||
            m.contains("signature") ||
            m.contains("10:") ||
            m.contains("reauth") ||
            m.contains("cannot find a matching") ||
            m.contains("no credentials")
    }

    fun attemptAutoSignIn(
        context: Context,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val activity = context.findActivity() ?: run {
            onUnauthenticated()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun signInWithGoogle(
        context: Context,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit
    ) {
        val activity = context.findActivity() ?: run {
            onAuthError("No se encontró la pantalla activa para iniciar sesión.")
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Falta configurar el acceso con Google (default_web_client_id).")
            return
        }
        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Tipo de credencial inesperado (${cred.type}).")
                }
            } catch (e: GetCredentialCancellationException) {
                val msg = e.message.orEmpty()
                Log.w(TAG, "Google Sign-In cancelled or dismissed: $msg", e)
                if (isLikelyConfigError(msg)) {
                    onAuthError(buildConfigHint(context, msg))
                } else if (msg.isNotBlank() && !msg.contains("cancelled by the user", ignoreCase = true) && !msg.contains("canceled by the user", ignoreCase = true)) {
                    onAuthError(buildConfigHint(context, msg))
                } else {
                    onAuthCancelled()
                }
            } catch (e: GetCredentialException) {
                val msg = "${e.type}: ${e.message.orEmpty()}"
                Log.e(TAG, "Credential Manager error: $msg", e)
                onAuthError(buildConfigHint(context, msg))
            } catch (e: FirebaseAuthException) {
                val msg = "${e.errorCode}: ${e.localizedMessage.orEmpty()}"
                Log.e(TAG, "Firebase Auth error: $msg", e)
                onAuthError("Error de Firebase Auth ($msg).")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                val msg = e.localizedMessage ?: e.javaClass.simpleName
                if (isLikelyConfigError(msg)) {
                    onAuthError(buildConfigHint(context, msg))
                } else {
                    onAuthError("No se pudo iniciar sesión con Google: $msg")
                }
            }
        }
    }

    fun signOut(
        context: Context,
        scope: CoroutineScope,
        onBeforeAuthSignOut: () -> Unit,
        onSignOutComplete: () -> Unit
    ) {
        val credentialManager = CredentialManager.create(context)
        scope.launch {
            withContext(NonCancellable) {
                onBeforeAuthSignOut()
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}
