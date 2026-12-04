package com.igor.atalhos

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class Account(val name: String?, val email: String?, val photoUrl: String?)

/** Login Google (Firebase Auth + Credential Manager), no mesmo modelo da Bíblia. */
object Auth {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun current(): Account? = try {
        val u = FirebaseAuth.getInstance().currentUser ?: return null
        Account(u.displayName, u.email, u.photoUrl?.toString())
    } catch (_: Exception) { null }

    fun listen(ctx: Context) {
        try {
            val app = ctx.applicationContext
            FirebaseAuth.getInstance().addAuthStateListener { auth ->
                val u = auth.currentUser
                scope.launch {
                    Store.setGoogleProfile(app, u?.displayName, u?.photoUrl?.toString())
                    Widgets.updateAll(app)
                }
            }
        } catch (_: Exception) { }
    }

    suspend fun signIn(activity: Activity): String? = try {
        val webClientId = activity.getString(R.string.default_web_client_id)
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()
        val cred = CredentialManager.create(activity).getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val g = GoogleIdTokenCredential.createFrom(cred.data)
            FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(g.idToken, null)).await()
            null
        } else "Não foi possível entrar com o Google."
    } catch (_: GetCredentialCancellationException) {
        null
    } catch (_: NoCredentialException) {
        "Nenhuma conta Google encontrada no aparelho."
    } catch (e: Exception) {
        "Falha no login: ${e.message ?: "erro desconhecido"}"
    }

    fun signOut() {
        try { FirebaseAuth.getInstance().signOut() } catch (_: Exception) { }
    }
}
