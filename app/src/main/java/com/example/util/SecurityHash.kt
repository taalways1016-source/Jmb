package com.example.util

import java.security.MessageDigest

object SecurityHash {
    fun claimTokenHash(username: String, rollNumber: String, accessCode: String): String {
        val cleanUser = username.trim().lowercase()
        val cleanRoll = rollNumber.trim().lowercase()
        val cleanCode = accessCode.trim()
        val raw = "$cleanUser|$cleanRoll|$cleanCode"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
