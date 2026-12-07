package com.example.expathousing.util

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtils {

    private val secureRandom = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(StandardCharsets.UTF_8)
        val hashBytes = digest.digest(input)
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        val computed = hashPassword(password, salt).toByteArray(StandardCharsets.UTF_8)
        val expected = expectedHash.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(computed, expected)
    }
}
