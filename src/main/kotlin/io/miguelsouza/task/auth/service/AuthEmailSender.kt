package io.miguelsouza.task.auth.service

import java.time.Instant

interface AuthEmailSender {
    fun sendVerification(email: String, token: String, expiresAt: Instant)
    fun sendPasswordReset(email: String, token: String, expiresAt: Instant)
}
