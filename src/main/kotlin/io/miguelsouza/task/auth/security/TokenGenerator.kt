package io.miguelsouza.task.auth.security

import org.springframework.stereotype.Component
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

interface TokenGenerator {
    fun generate(): String
    fun hash(token: String): String
}

@Component
class Sha256TokenGenerator : TokenGenerator {
    private val secureRandom = SecureRandom()

    override fun generate(): String = Base64.getUrlEncoder().withoutPadding()
        .encodeToString(ByteArray(32).also(secureRandom::nextBytes))

    override fun hash(token: String): String = MessageDigest.getInstance("SHA-256")
        .digest(token.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
}
