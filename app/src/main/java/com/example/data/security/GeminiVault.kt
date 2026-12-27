package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.InvalidKeyException
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class BiometricStatus {
    AVAILABLE,
    NOT_ENROLLED,
    UNAVAILABLE
}

/**
 * Hardware-backed Android Keystore (AES-256-GCM) vault for the user's own Gemini API key.
 * Encrypted blobs live in `gemini_secure_vault.xml`, excluded from Auto Backup & device transfer.
 * Keys are never logged.
 */
class GeminiVault(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Volatile
    private var lastDecryptKeyInvalidated: Boolean = false

    fun getBiometricStatus(): BiometricStatus {
        val manager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return when (manager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
            else -> BiometricStatus.UNAVAILABLE
        }
    }

    fun hasSavedKey(): Boolean =
        !prefs.getString(KEY_CIPHERTEXT, null).isNullOrBlank() &&
            !prefs.getString(KEY_IV, null).isNullOrBlank()

    fun isKeyInvalidated(): Boolean = lastDecryptKeyInvalidated

    fun saveKey(rawKey: String) {
        val cleaned = rawKey.trim()
        require(cleaned.length >= 16) { "La API key parece demasiado corta." }
        val secretKey = try {
            getOrCreateSecretKey()
        } catch (_: UnrecoverableKeyException) {
            deleteKeyStoreEntry()
            getOrCreateSecretKey()
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        try {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        } catch (_: KeyPermanentlyInvalidatedException) {
            deleteKeyStoreEntry()
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        } catch (_: InvalidKeyException) {
            deleteKeyStoreEntry()
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        }
        val encrypted = cipher.doFinal(cleaned.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        lastDecryptKeyInvalidated = false
        prefs.edit()
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString(KEY_MASKED_HINT, "••••${cleaned.takeLast(4)}")
            .commit()
    }

    fun getMaskedHint(): String? = prefs.getString(KEY_MASKED_HINT, null)

    fun decryptKey(): String? {
        val ctBase64 = prefs.getString(KEY_CIPHERTEXT, null) ?: return null
        val ivBase64 = prefs.getString(KEY_IV, null) ?: return null
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            val plainBytes = cipher.doFinal(Base64.decode(ctBase64, Base64.NO_WRAP))
            lastDecryptKeyInvalidated = false
            String(plainBytes, Charsets.UTF_8)
        } catch (_: KeyPermanentlyInvalidatedException) {
            lastDecryptKeyInvalidated = true
            null
        } catch (_: UnrecoverableKeyException) {
            lastDecryptKeyInvalidated = true
            null
        } catch (_: InvalidKeyException) {
            lastDecryptKeyInvalidated = true
            null
        } catch (_: Exception) {
            null
        }
    }

    fun clearKey() {
        lastDecryptKeyInvalidated = false
        prefs.edit()
            .remove(KEY_CIPHERTEXT)
            .remove(KEY_IV)
            .remove(KEY_MASKED_HINT)
            .commit()
    }

    fun promptBiometric(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (getBiometricStatus() != BiometricStatus.AVAILABLE) {
            onError("No hay biometría ni bloqueo de pantalla configurado en este dispositivo.")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                ) {
                    onError(errString.toString())
                }
            }
        }
        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }

    private fun deleteKeyStoreEntry() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "mi_coleccion_gemini_vault_key"
        private const val PREFS_NAME = "gemini_secure_vault"
        private const val KEY_CIPHERTEXT = "enc_key_ct"
        private const val KEY_IV = "enc_key_iv"
        private const val KEY_MASKED_HINT = "enc_key_hint"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
