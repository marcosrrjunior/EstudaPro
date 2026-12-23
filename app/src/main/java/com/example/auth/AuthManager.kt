package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun getDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun isFirebaseInitialized(context: Context): Boolean = try {
    val appContext = context.applicationContext
    FirebaseApp.getApps(appContext).isNotEmpty() || FirebaseApp.initializeApp(appContext) != null
} catch (e: Exception) {
    Log.w("Auth", "Firebase não inicializado: ${e.message}")
    false
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (!isFirebaseInitialized(context)) {
        onUnauthenticated()
        return
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = getDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Não foi possível iniciar o login sem uma Activity válida.")
        return
    }
    if (!isFirebaseInitialized(context)) {
        onAuthError("Configuração do Firebase ausente neste APK (google-services.json). Adicione o secret GOOGLE_SERVICES_JSON no GitHub e gere um novo APK.")
        return
    }
    val clientId = getDefaultWebClientId(context) ?: run {
        onAuthError("Configuração do Google Sign-In ausente (google-services.json).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withTimeout(25_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                if (Firebase.auth.currentUser != null) {
                    onAuthSuccess()
                } else {
                    onAuthError("Login concluído no Google, mas a sessão do Firebase não foi criada.")
                }
            } else {
                onAuthError("Tipo de credencial inesperado: ${cred.type}")
            }
        } catch (e: GetCredentialCancellationException) {
            val msg = e.errorMessage?.toString().orEmpty().ifBlank { e.message.orEmpty() }
            Log.w("Auth", "Google Sign-In cancelled or dismissed: $msg", e)
            val looksLikeConfigError = msg.contains("28444") ||
                msg.contains("developer", ignoreCase = true) ||
                msg.contains("reauth", ignoreCase = true) ||
                msg.contains("cannot find", ignoreCase = true)
            if (looksLikeConfigError) {
                onAuthError("Erro de configuração OAuth/SHA-1 no Google Sign-In: $msg")
            } else {
                onAuthCancelled()
            }
        } catch (e: NoCredentialException) {
            Log.e("Auth", "No Google credentials available", e)
            onAuthError("Nenhuma conta Google disponível ou SHA-1 do APK não autorizado no Firebase. (${e.message ?: "NoCredentialException"})")
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Credential Manager error: ${e.type} - ${e.errorMessage}", e)
            val detail = e.errorMessage?.toString().orEmpty().ifBlank { e.message.orEmpty() }
            val hint = if (detail.contains("28444") || detail.contains("developer", ignoreCase = true) || detail.contains("10:")) {
                " (Provável SHA-1 da chave de assinatura diferente do cadastrado no Firebase.)"
            } else {
                ""
            }
            onAuthError("Falha no login Google [${e.type}]: ${detail.ifBlank { "sem detalhes" }}$hint")
        } catch (e: TimeoutCancellationException) {
            Log.e("Auth", "Firebase signInWithCredential timed out", e)
            onAuthError("Tempo esgotado ao autenticar no Firebase. Verifique sua internet e tente novamente.")
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "FirebaseAuthException: ${e.errorCode} - ${e.message}", e)
            onAuthError("Erro no Firebase Auth [${e.errorCode}]: ${e.localizedMessage ?: e.message ?: "falha desconhecida"}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError("${e.javaClass.simpleName}: ${e.localizedMessage ?: e.message ?: "Falha ao entrar com Google."}")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to sign out from Firebase: ${e.message}")
                }
                onSignOutComplete()
            }
        }
    }
}
