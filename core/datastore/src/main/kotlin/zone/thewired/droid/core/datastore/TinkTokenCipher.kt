package zone.thewired.droid.core.datastore

import android.content.Context
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import java.security.GeneralSecurityException
import java.util.Base64

/**
 * A [TokenCipher] using AES-256-GCM from Tink, with the keyset wrapped by a key
 * in the Android Keystore (decision 7).
 */
public class TinkTokenCipher(
    context: Context,
) : TokenCipher {
    /** The authenticated cipher backed by the wrapped keyset. */
    private val aead: Aead

    init {
        AeadConfig.register()
        aead =
            AndroidKeysetManager
                .Builder()
                .withSharedPref(context, KEYSET_NAME, PREFERENCE_FILE)
                .withKeyTemplate(KeyTemplates.get(KEY_TEMPLATE))
                .withMasterKeyUri(MASTER_KEY_URI)
                .build()
                .keysetHandle
                .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    override fun encrypt(
        plaintext: String,
        associatedData: String,
    ): String {
        val encrypted = aead.encrypt(plaintext.toByteArray(Charsets.UTF_8), associatedData.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(encrypted)
    }

    override fun decrypt(
        ciphertext: String,
        associatedData: String,
    ): String? =
        try {
            val decrypted =
                aead.decrypt(
                    Base64.getDecoder().decode(ciphertext),
                    associatedData.toByteArray(Charsets.UTF_8),
                )
            String(decrypted, Charsets.UTF_8)
        } catch (ignored: GeneralSecurityException) {
            null
        } catch (ignored: IllegalArgumentException) {
            null
        }

    private companion object {
        /** The name of the keyset inside the preference file. */
        const val KEYSET_NAME = "wired_token_keyset"

        /** The preference file holding the wrapped keyset. */
        const val PREFERENCE_FILE = "wired_token_prefs"

        /** The Tink key template for new keysets. */
        const val KEY_TEMPLATE = "AES256_GCM"

        /** The Android Keystore key that wraps the keyset. */
        const val MASTER_KEY_URI = "android-keystore://wired_token_master_key"
    }
}
