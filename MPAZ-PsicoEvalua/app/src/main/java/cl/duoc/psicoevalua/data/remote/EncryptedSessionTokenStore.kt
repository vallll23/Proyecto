package cl.duoc.psicoevalua.data.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import cl.duoc.psicoevalua.domain.repository.RepositoryException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class EncryptedSessionTokenStore(
    context: Context,
    private val preferencesName: String = "psicoevalua_secure_session",
    private val keyAlias: String = "cl.duoc.psicoevalua.session-token"
) : SessionTokenStore {
    private val preferences = context.applicationContext.getSharedPreferences(
        preferencesName,
        Context.MODE_PRIVATE
    )

    @Synchronized
    override fun currentAccessToken(): String? {
        val ivValue = preferences.getString(TOKEN_IV, null)
        val encryptedValue = preferences.getString(TOKEN_VALUE, null)
        if (ivValue == null && encryptedValue == null) return null
        if (ivValue == null || encryptedValue == null) {
            throw RepositoryException("No se pudo recuperar la sesión segura.")
        }

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                existingKey() ?: throw GeneralSecurityException("No existe la llave segura de sesión."),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, Base64.decode(ivValue, Base64.NO_WRAP))
            )
            String(cipher.doFinal(Base64.decode(encryptedValue, Base64.NO_WRAP)), Charsets.UTF_8)
                .takeIf(String::isNotBlank)
                ?: throw RepositoryException("La sesión guardada está vacía.")
        } catch (error: GeneralSecurityException) {
            throw RepositoryException("No se pudo descifrar la sesión guardada.", error)
        } catch (error: IllegalArgumentException) {
            throw RepositoryException("La sesión guardada tiene un formato inválido.", error)
        }
    }

    @Synchronized
    override fun saveAccessToken(token: String) {
        require(token.isNotBlank()) { "El token de sesión no puede estar vacío." }
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encryptedValue = Base64.encodeToString(cipher.doFinal(token.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            val ivValue = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val saved = preferences.edit()
                .putString(TOKEN_IV, ivValue)
                .putString(TOKEN_VALUE, encryptedValue)
                .commit()
            check(saved) { "No se pudo guardar la sesión segura." }
        } catch (error: GeneralSecurityException) {
            throw RepositoryException("No se pudo proteger la sesión en este dispositivo.", error)
        }
    }

    @Synchronized
    override fun clear() {
        val removed = preferences.edit().remove(TOKEN_IV).remove(TOKEN_VALUE).commit()
        check(removed) { "No se pudo borrar la sesión guardada." }
        try {
            keyStore().deleteEntry(keyAlias)
        } catch (error: GeneralSecurityException) {
            throw RepositoryException("No se pudo eliminar la llave segura de sesión.", error)
        }
    }

    private fun getOrCreateKey(): SecretKey =
        existingKey() ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build()
            )
            generateKey()
        }

    private fun existingKey(): SecretKey? = keyStore().getKey(keyAlias, null) as? SecretKey

    private fun keyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH_BITS = 128
        const val TOKEN_IV = "token_iv"
        const val TOKEN_VALUE = "token_value"
    }
}
