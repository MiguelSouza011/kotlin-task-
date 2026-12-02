package io.miguelsouza.task.auth.domain.policy

import io.miguelsouza.task.auth.service.AuthException
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class PasswordPolicy(
    private val passwordEncoder: PasswordEncoder
) {
    companion object {
        const val MIN_LENGTH = 12
        const val MAX_UTF8_BYTES = 72
    }

    fun isValid(password: String): Boolean =
        password.length >= MIN_LENGTH && password.toByteArray(Charsets.UTF_8).size <= MAX_UTF8_BYTES

    fun validateOrThrow(password: String) {
        if (!isValid(password)) {
            throw AuthException(
                HttpStatus.BAD_REQUEST,
                "A senha deve ter no mínimo $MIN_LENGTH caracteres e até $MAX_UTF8_BYTES bytes UTF-8."
            )
        }
    }

    fun matchesSafely(rawPassword: String, encodedHash: String): Boolean {
        if (rawPassword.toByteArray(Charsets.UTF_8).size > MAX_UTF8_BYTES) return false
        return passwordEncoder.matches(rawPassword, encodedHash)
    }

    fun encode(rawPassword: String): String =
        checkNotNull(passwordEncoder.encode(rawPassword)) {
            "O codificador de senha retornou um valor nulo."
        }
}
