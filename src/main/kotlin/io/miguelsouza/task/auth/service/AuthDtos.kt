package io.miguelsouza.task.auth.service

import io.miguelsouza.task.auth.domain.model.User
import java.time.Instant

data class RegistrationResult(
    val userId: Long,
    val email: String,
    val status: String
)

data class UserProfile(
    val id: Long,
    val name: String,
    val email: String,
    val roles: List<String>
)

data class LoginResult(
    val accessToken: String,
    val tokenType: String,
    val expiresAt: Instant,
    val user: UserProfile
)

internal fun String.normalizeEmail(): String = trim().lowercase()

internal fun User.toProfile(): UserProfile = UserProfile(
    id = requireNotNull(id),
    name = name,
    email = email,
    roles = roleNames()
)
