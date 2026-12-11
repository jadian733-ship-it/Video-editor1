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
import com.example.security.KairoEncryptedVault
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class KairoAuthManager(
    private val authProvider: () -> FirebaseAuth? = { null },
    private val encryptedVault: KairoEncryptedVault? = null,
) {
    private val auth: FirebaseAuth?
        get() = authProvider()

    fun currentUser(): FirebaseUser? = auth?.currentUser

    fun observeUser(): Flow<FirebaseUser?> = auth?.authStateFlow() ?: flowOf(null)

    fun attemptAutoSignIn(
        context: Context,
        scope: CoroutineScope,
        onComplete: () -> Unit = {},
    ) {
        val firebaseAuth = auth
        if (firebaseAuth == null || firebaseAuth.currentUser != null) {
            onComplete()
            return
        }
        val activity = context.findActivity() ?: run {
            onComplete()
            return
        }
        val clientId = resolveWebClientId(context)
        if (clientId.isNullOrBlank()) {
            onComplete()
            return
        }
        val (credentialManager, request) = runCatching {
            val cm = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            cm to GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
        }.getOrElse {
            onComplete()
            return
        }

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Silent auto sign-in fallback: keep offline studio ready; interactive button handles login.
            } finally {
                onComplete()
            }
        }
    }

    fun signInWithGoogle(
        activityContext: Context,
        scope: CoroutineScope,
        onSuccess: (FirebaseUser) -> Unit,
        onCancelled: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onError("Cloud sign-in is unavailable because Firebase failed to initialize on this device.")
            return
        }
        val activity = activityContext.findActivity()
        if (activity == null) {
            onError("Unable to launch Google Sign-In without an active screen.")
            return
        }
        val clientId = resolveWebClientId(activity)

        scope.launch {
            // Check if a federated OAuth login just finished returning from browser
            val pending = runCatching { firebaseAuth.pendingAuthResult?.await() }.getOrNull()
            val pendingUser = pending?.user
            if (pendingUser != null) {
                onSuccess(pendingUser)
                return@launch
            }

            if (!clientId.isNullOrBlank()) {
                try {
                    val cm = CredentialManager.create(activity)
                    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(signInOption)
                        .build()
                    val cred = cm.getCredential(activity, request).credential
                    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                        val result = firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                        val user = result.user ?: firebaseAuth.currentUser
                        if (user != null) {
                            onSuccess(user)
                        } else {
                            onError("Authentication completed without a user profile.")
                        }
                        return@launch
                    }
                } catch (e: GetCredentialCancellationException) {
                    Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
                    onCancelled()
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: GetCredentialException) {
                    Log.w("Auth", "Credential Manager unavailable or empty (${e.type}); trying browser Google OAuth", e)
                } catch (e: Exception) {
                    Log.w("Auth", "Credential Manager error; trying browser Google OAuth: ${e.message}", e)
                }
            }

            // Fallback: real Google OAuth web flow via Firebase Auth (works even without GMS Credential Manager)
            try {
                val provider = OAuthProvider.newBuilder("google.com")
                    .addCustomParameter("prompt", "select_account")
                    .build()
                val result = firebaseAuth.startActivityForSignInWithProvider(activity, provider).await()
                val user = result.user ?: firebaseAuth.currentUser
                if (user != null) {
                    onSuccess(user)
                } else {
                    onError("Google sign-in did not return an account.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage.orEmpty()
                if (msg.contains("canceled", ignoreCase = true) || msg.contains("cancelled", ignoreCase = true)) {
                    onCancelled()
                } else {
                    Log.e("Auth", "Google Sign-In failed", e)
                    onError(msg.ifBlank { "Google Sign-In failed. Check network connection or Play Services." })
                }
            }
        }
    }

    fun signOut(
        context: Context,
        scope: CoroutineScope,
        beforeSignOutCleanup: suspend () -> Unit = {},
        onComplete: () -> Unit = {},
    ) {
        val firebaseAuth = auth
        scope.launch {
            withContext(NonCancellable) {
                runCatching { beforeSignOutCleanup() }
                try {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    firebaseAuth?.signOut()
                    onComplete()
                }
            }
        }
    }

    suspend fun deleteAccount(
        context: Context,
        deleteRemoteData: suspend (String) -> Unit,
    ): Result<Unit> = withContext(NonCancellable) {
        val user = auth?.currentUser ?: return@withContext Result.failure(IllegalStateException("Not signed in."))
        return@withContext try {
            deleteRemoteData(user.uid)
            user.delete().await()
            runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun resolveWebClientId(context: Context): String? {
        encryptedVault?.getRuntimeWebClientId()?.let { return it }
        return runCatching {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName,
            )
            if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
        }.getOrNull()
    }
}
