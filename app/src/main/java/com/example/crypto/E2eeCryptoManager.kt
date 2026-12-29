package com.example.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedEnvelope(
    val ciphertextBase64: String,
    val ivBase64: String,
    val senderPublicKeyBase64: String,
    val scheme: String = SCHEME_ID,
) {
    companion object {
        const val SCHEME_ID = "ECDH-P256-HKDF-AES256GCM-v1"
    }
}

/**
 * Genuine device-side End-to-End Encryption manager using standard cryptographic primitives:
 * - Identity keypair: ECDH on NIST P-256 (secp256r1)
 * - Key derivation: RFC 5869 HKDF-SHA256
 * - Payload cipher: AES-256-GCM (96-bit random IV, 128-bit authentication tag)
 * - Private key at rest: Wrapped by an AndroidKeyStore AES-256-GCM master key.
 *
 * The backend only ever receives Base64 ciphertext, random IV, and sender public key.
 */
class E2eeCryptoManager(context: Context, private val userId: String) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    private val masterKeyAlias = "dosti_e2ee_master_$userId"
    private val pubPrefKey = "pub_$userId"
    private val privWrappedPrefKey = "priv_wrapped_$userId"
    private val privIvPrefKey = "priv_iv_$userId"

    @Volatile
    private var cachedKeyPair: KeyPair? = null

    fun getOrCreateKeyPair(): KeyPair {
        cachedKeyPair?.let { return it }
        synchronized(this) {
            cachedKeyPair?.let { return it }
            val loaded = loadWrappedKeyPair()
            if (loaded != null) {
                cachedKeyPair = loaded
                return loaded
            }
            val generator = KeyPairGenerator.getInstance("EC")
            generator.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
            val fresh = generator.generateKeyPair()
            saveWrappedKeyPair(fresh)
            cachedKeyPair = fresh
            return fresh
        }
    }

    fun getPublicKeyBase64(): String =
        Base64.encodeToString(getOrCreateKeyPair().public.encoded, Base64.NO_WRAP)

    fun fingerprintOf(publicKeyBase64: String): String {
        if (publicKeyBase64.isBlank()) return "Unavailable"
        return runCatching {
            val bytes = Base64.decode(publicKeyBase64, Base64.DEFAULT)
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            digest.take(12).joinToString(" ") { b -> "%02X".format(b) }
        }.getOrDefault("Invalid key")
    }

    fun encryptForPeer(plaintext: String, peerPublicKeyBase64: String, conversationId: String): EncryptedEnvelope {
        val ownKeyPair = getOrCreateKeyPair()
        val peerPublicKey = decodePublicKey(peerPublicKeyBase64)
        val aesKey = deriveSessionKey(ownKeyPair.private, peerPublicKey, conversationId)

        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(conversationId.toByteArray(StandardCharsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))

        return EncryptedEnvelope(
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            senderPublicKeyBase64 = getPublicKeyBase64(),
        )
    }

    fun decryptMessage(
        ciphertextBase64: String,
        ivBase64: String,
        remotePublicKeyBase64: String,
        conversationId: String,
    ): String {
        val ownKeyPair = getOrCreateKeyPair()
        val remoteKey = decodePublicKey(remotePublicKeyBase64)
        val aesKey = deriveSessionKey(ownKeyPair.private, remoteKey, conversationId)

        val ciphertext = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(conversationId.toByteArray(StandardCharsets.UTF_8))
        val plainBytes = cipher.doFinal(ciphertext)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    private fun decodePublicKey(base64: String): PublicKey {
        val encoded = Base64.decode(base64, Base64.NO_WRAP)
        val keyFactory = KeyFactory.getInstance("EC")
        return keyFactory.generatePublic(X509EncodedKeySpec(encoded))
    }

    private fun deriveSessionKey(privateKey: PrivateKey, publicKey: PublicKey, info: String): SecretKeySpec {
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(privateKey)
        agreement.doPhase(publicKey, true)
        val sharedSecret = agreement.generateSecret()
        val salt = "Dosti-E2EE-Salt-v1".toByteArray(StandardCharsets.UTF_8)
        val infoBytes = info.toByteArray(StandardCharsets.UTF_8)
        val derived = hkdfSha256(sharedSecret, salt, infoBytes, 32)
        return SecretKeySpec(derived, "AES")
    }

    private fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val extractMac = Mac.getInstance("HmacSHA256")
        extractMac.init(SecretKeySpec(salt, "HmacSHA256"))
        val prk = extractMac.doFinal(ikm)

        val expandMac = Mac.getInstance("HmacSHA256")
        expandMac.init(SecretKeySpec(prk, "HmacSHA256"))
        val result = ByteArray(length)
        var t = ByteArray(0)
        var offset = 0
        var counter = 1
        while (offset < length) {
            expandMac.reset()
            expandMac.update(t)
            expandMac.update(info)
            expandMac.update(counter.toByte())
            t = expandMac.doFinal()
            val copyLen = minOf(t.size, length - offset)
            System.arraycopy(t, 0, result, offset, copyLen)
            offset += copyLen
            counter++
        }
        return result
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(masterKeyAlias, null) as? SecretKey
        if (existing != null) return existing

        val spec = KeyGenParameterSpec.Builder(
            masterKeyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun saveWrappedKeyPair(keyPair: KeyPair) {
        val masterKey = getOrCreateMasterKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val wrappedPriv = cipher.doFinal(keyPair.private.encoded)
        prefs.edit()
            .putString(pubPrefKey, Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP))
            .putString(privWrappedPrefKey, Base64.encodeToString(wrappedPriv, Base64.NO_WRAP))
            .putString(privIvPrefKey, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    private fun loadWrappedKeyPair(): KeyPair? = runCatching {
        val pubB64 = prefs.getString(pubPrefKey, null) ?: return null
        val privB64 = prefs.getString(privWrappedPrefKey, null) ?: return null
        val ivB64 = prefs.getString(privIvPrefKey, null) ?: return null
        val masterKey = getOrCreateMasterKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            masterKey,
            GCMParameterSpec(GCM_TAG_BITS, Base64.decode(ivB64, Base64.NO_WRAP))
        )
        val privBytes = cipher.doFinal(Base64.decode(privB64, Base64.NO_WRAP))
        val pubBytes = Base64.decode(pubB64, Base64.NO_WRAP)
        val kf = KeyFactory.getInstance("EC")
        KeyPair(
            kf.generatePublic(X509EncodedKeySpec(pubBytes)),
            kf.generatePrivate(PKCS8EncodedKeySpec(privBytes))
        )
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "dosti_e2ee_keystore_wrapped"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128

        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("dosti-chat-lock:$pin".toByteArray(StandardCharsets.UTF_8))
            return Base64.encodeToString(digest, Base64.NO_WRAP)
        }
    }
}
