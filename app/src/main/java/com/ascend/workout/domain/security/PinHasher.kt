package com.ascend.workout.domain.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class HashedPin(
    val saltBase64: String,
    val hashBase64: String
)

object PinHasher {
    const val MIN_PIN_LENGTH = 4
    const val MAX_PIN_LENGTH = 6
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all(Char::isDigit)

    fun hashPin(pin: String): HashedPin {
        require(isValidPinFormat(pin)) {
            "PIN must be $MIN_PIN_LENGTH to $MAX_PIN_LENGTH digits"
        }
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = pbkdf2(pin.toCharArray(), salt)
        val encoder = Base64.getEncoder()
        return HashedPin(
            saltBase64 = encoder.encodeToString(salt),
            hashBase64 = encoder.encodeToString(hash)
        )
    }

    fun verifyPin(
        candidatePin: String,
        saltBase64: String,
        expectedHashBase64: String
    ): Boolean {
        if (!isValidPinFormat(candidatePin)) return false
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return runCatching {
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(saltBase64)
            val expectedHash = decoder.decode(expectedHashBase64)
            val actualHash = pbkdf2(candidatePin.toCharArray(), salt)
            MessageDigest.isEqual(actualHash, expectedHash)
        }.getOrDefault(false)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
