package io.miguelsouza.task.auth.domain.event

import java.time.Instant

data class PasswordResetRequestedEvent(
    val email: String,
    val token: String,
    val expiresAt: Instant
)
