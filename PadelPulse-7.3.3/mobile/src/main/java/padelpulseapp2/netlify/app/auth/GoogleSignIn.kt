package padelpulseapp2.netlify.app.auth

import android.app.Activity
import android.content.Context
import android.os.CancellationSignal
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import padelpulseapp2.netlify.app.R
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * 7.3.3: "Continuar con Google" con Credential Manager.
 *
 * Android enseña las cuentas de Google del movil; la elegida nos da un
 * id_token que la web entrega a Supabase (grant_type=id_token). Aqui no se
 * guarda nada ni se habla con ningun servidor.
 *
 * Nonce: a Google va el SHA-256 (hex) y a Supabase el original, que es lo
 * que Supabase comprueba contra el que viene dentro del token.
 */
object GoogleSignIn {
    private const val TAG = "PadelPulseGoogle"

    fun webClientId(ctx: Context): String =
        runCatching { ctx.getString(R.string.google_web_client_id).trim() }.getOrDefault("")

    /** Sin el ID de cliente web puesto, el boton no se enseña. */
    fun configured(ctx: Context): Boolean =
        webClientId(ctx).endsWith(".apps.googleusercontent.com")

    /**
     * Resultado: ok, idToken, nonce (el original, para Supabase) y error:
     * "cancel" si el usuario cerro el selector, "no_config", "no_accounts" o
     * el texto del fallo.
     */
    fun start(activity: Activity, onResult: (Boolean, String, String, String) -> Unit) {
        if (!configured(activity)) { onResult(false, "", "", "no_config"); return }

        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
            .let { Base64.encodeToString(it, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING) }
        val hashed = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            .joinToString("") { "%02x".format(it) }

        val option = GetSignInWithGoogleOption.Builder(webClientId(activity))
            .setNonce(hashed)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        runCatching {
            CredentialManager.create(activity).getCredentialAsync(
                activity, request, CancellationSignal(), ContextCompat.getMainExecutor(activity),
                object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                    override fun onResult(result: GetCredentialResponse) {
                        val c = result.credential
                        if (c is CustomCredential &&
                            c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                            runCatching { GoogleIdTokenCredential.createFrom(c.data) }
                                .onSuccess { onResult(true, it.idToken, raw, "") }
                                .onFailure {
                                    Log.w(TAG, "Token de Google no valido", it)
                                    onResult(false, "", "", it.message ?: "token")
                                }
                        } else {
                            onResult(false, "", "", "tipo de credencial inesperado")
                        }
                    }

                    override fun onError(e: GetCredentialException) {
                        Log.w(TAG, "Google: ${e.type} ${e.message}")
                        val err = when (e) {
                            is GetCredentialCancellationException -> "cancel"
                            is NoCredentialException -> "no_accounts"
                            else -> (e.message ?: e.type)
                        }
                        onResult(false, "", "", err)
                    }
                }
            )
        }.onFailure {
            Log.e(TAG, "No se pudo abrir Google", it)
            onResult(false, "", "", it.message ?: "error")
        }
    }
}
