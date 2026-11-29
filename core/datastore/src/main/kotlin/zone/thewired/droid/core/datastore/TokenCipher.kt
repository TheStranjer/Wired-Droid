package zone.thewired.droid.core.datastore

/**
 * Encrypts and decrypts token text. Ciphertexts are Base64 strings, and each is
 * bound to the associated data it was encrypted with.
 */
public interface TokenCipher {
    /** The Base64 ciphertext of [plaintext], bound to [associatedData]. */
    public fun encrypt(
        plaintext: String,
        associatedData: String,
    ): String

    /** The plaintext of [ciphertext], or null when it does not authenticate against [associatedData]. */
    public fun decrypt(
        ciphertext: String,
        associatedData: String,
    ): String?
}
