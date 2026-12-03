package com.unp.emprendepiura.backend.core.security

import java.security.MessageDigest

/**
 * Compatible con HashUtil.kt de la app Android y database_setup.sql:
 * SHA-256('UNP_MARKET_2026:' + password)
 */
object PasswordHasher {

    private const val SALT_PREFIX = "UNP_MARKET_2026:"

    fun hash(rawPassword: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((SALT_PREFIX + rawPassword).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun matches(rawPassword: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        return hash(rawPassword).equals(storedHash.trim(), ignoreCase = true)
    }
}
