package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun Context?.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

object GoogleAuthHelper {

    private const val TAG = "GoogleAuthHelper"

    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        val existing = FirebaseAuth.getInstance().currentUser
        if (existing != null) return existing
        val activity = context.findActivity() ?: return null
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
        if (clientId.isNullOrBlank()) return null

        return try {
            val credentialManager = CredentialManager.create(activity)
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(clientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await().user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            null
        } catch (e: Exception) {
            Log.d(TAG, "Silent auto sign-in skipped: ${e.message}")
            null
        }
    }

    data class SigningFingerprints(
        val packageName: String,
        val sha1: String,
        val sha256: String
    )

    class GoogleSignInFailure(
        override val message: String,
        val shaMismatch: Boolean,
        val fingerprints: SigningFingerprints?
    ) : Exception(message)

    suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Activity topilmadi"))
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
        if (clientId.isNullOrBlank()) {
            val fps = getSigningFingerprints(context)
            return Result.failure(
                GoogleSignInFailure(
                    message = "Google Sign-In sozlanmagan: Firebase Console ga yangi SHA-1 va SHA-256 kalitlarini qo'shib google-services.json ni yangilang.",
                    shaMismatch = true,
                    fingerprints = fps
                )
            )
        }

        val credentialManager = CredentialManager.create(activity)
        val fps = getSigningFingerprints(context)
        return try {
            val option = GetSignInWithGoogleOption.Builder(clientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = credentialManager.getCredential(activity, request)
            handleGoogleCredential(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (firstErr: GetCredentialCancellationException) {
            val detail = "${firstErr.type}: ${firstErr.message.orEmpty()}"
            Log.w(TAG, "GetSignInWithGoogleOption cancelled/rejected: $detail", firstErr)
            // Xiaomi/HyperOS & Play Services often return GetCredentialCancellationException
            // AFTER picking an account when SHA-1/SHA-256 doesn't match Firebase Console.
            try {
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setServerClientId(clientId)
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                val result = credentialManager.getCredential(activity, fallbackRequest)
                handleGoogleCredential(result.credential)
            } catch (e: CancellationException) {
                throw e
            } catch (fallbackErr: Exception) {
                Log.e(TAG, "Google sign-in fallback after cancel failed", fallbackErr)
                Result.failure(
                    formatGoogleSignInError(
                        context = context,
                        error = fallbackErr,
                        fps = fps,
                        isAfterAccountPickCancel = true
                    )
                )
            }
        } catch (firstErr: NoCredentialException) {
            Log.w(TAG, "GetSignInWithGoogleOption returned NoCredentialException; trying GetGoogleIdOption", firstErr)
            try {
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setServerClientId(clientId)
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                val result = credentialManager.getCredential(activity, fallbackRequest)
                handleGoogleCredential(result.credential)
            } catch (e: CancellationException) {
                throw e
            } catch (fallbackErr: Exception) {
                Log.e(TAG, "Google sign-in fallback failed", fallbackErr)
                Result.failure(formatGoogleSignInError(context, fallbackErr, fps))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Google sign-in failed", e)
            Result.failure(formatGoogleSignInError(context, e, fps))
        }
    }

    private suspend fun handleGoogleCredential(cred: androidx.credentials.Credential): Result<FirebaseUser> {
        return if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val user = FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await().user
            if (user != null) Result.success(user)
            else Result.failure(IllegalStateException("Foydalanuvchi ma'lumotlari olinmadi"))
        } else {
            Result.failure(IllegalStateException("Google hisob ma'lumoti noto'g'ri"))
        }
    }

    private fun formatGoogleSignInError(
        context: Context,
        error: Exception,
        fps: SigningFingerprints? = getSigningFingerprints(context),
        isAfterAccountPickCancel: Boolean = false
    ): Exception {
        val raw = error.message.orEmpty()
        val typeName = if (error is androidx.credentials.exceptions.GetCredentialException) {
            error.type
        } else {
            error.javaClass.simpleName
        }
        val lower = "$typeName $raw".lowercase()
        val looksLikeShaError = lower.contains("28444") ||
            lower.contains("developer") ||
            lower.contains("console") ||
            lower.contains("reauth") ||
            lower.contains("10:") ||
            lower.contains("not authorized") ||
            lower.contains("configuration") ||
            lower.contains("sha") ||
            lower.contains("credential") ||
            error is NoCredentialException ||
            error is GetCredentialCancellationException ||
            error is androidx.credentials.exceptions.GetCredentialProviderConfigurationException

        val userMessage = when {
            isAfterAccountPickCancel || error is GetCredentialCancellationException -> {
                if (raw.isNotBlank()) {
                    "Google kirish to'xtadi ($raw). Agar account tanlaganingizdan keyin yopilgan bo'lsa, quyidagi SHA-1 va SHA-256 kalitlarni Firebase Console ga qo'shing."
                } else {
                    "Google kirish to'xtadi. Agar account tanlaganingizdan keyin yopilgan bo'lsa, quyidagi SHA-1 va SHA-256 kalitlarni Firebase Console ga qo'shing."
                }
            }
            looksLikeShaError ->
                "Firebase Console da SHA-1 va SHA-256 kalitlarini shu ilovaniki bilan almashtiring." +
                    if (raw.isNotBlank()) " ($raw)" else ""
            else -> raw.ifBlank { "Google orqali kirishda xatolik ($typeName)" }
        }

        return if (fps != null) {
            GoogleSignInFailure(
                message = userMessage,
                shaMismatch = true,
                fingerprints = fps
            )
        } else {
            Exception(userMessage)
        }
    }

    @Suppress("DEPRECATION")
    fun getSigningFingerprints(context: Context): SigningFingerprints? {
        return runCatching {
            val pm = context.packageManager
            val certBytes = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
                )
                info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.GET_SIGNATURES
                )
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return null
            val sha1 = java.security.MessageDigest.getInstance("SHA-1").digest(certBytes)
                .joinToString(":") { "%02X".format(it) }
            val sha256 = java.security.MessageDigest.getInstance("SHA-256").digest(certBytes)
                .joinToString(":") { "%02X".format(it) }
            SigningFingerprints(
                packageName = context.packageName,
                sha1 = sha1,
                sha256 = sha256
            )
        }.getOrNull()
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            runCatching {
                val cm = CredentialManager.create(context)
                cm.clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching { FirebaseAuth.getInstance().signOut() }
        }
    }
}
