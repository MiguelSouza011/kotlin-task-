package io.miguelsouza.task.auth.service

import io.miguelsouza.task.auth.config.AuthProperties
import io.miguelsouza.task.auth.domain.event.PasswordResetRequestedEvent
import io.miguelsouza.task.auth.domain.model.PasswordReset
import io.miguelsouza.task.auth.domain.policy.PasswordPolicy
import io.miguelsouza.task.auth.repository.PasswordResetRepository
import io.miguelsouza.task.auth.repository.UserRepository
import io.miguelsouza.task.auth.repository.UserSessionRepository
import io.miguelsouza.task.auth.security.TokenGenerator
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.temporal.ChronoUnit

@Service
class PasswordResetService(
    private val users: UserRepository,
    private val passwordResets: PasswordResetRepository,
    private val sessions: UserSessionRepository,
    private val passwordPolicy: PasswordPolicy,
    private val tokenGenerator: TokenGenerator,
    private val mailEvents: AuthMailEventListener,
    private val eventPublisher: ApplicationEventPublisher,
    private val properties: AuthProperties,
    private val clock: Clock
) {
    @Transactional
    fun requestPasswordReset(rawEmail: String) {
        mailEvents.ensureAvailable()
        val user = users.lockByEmail(rawEmail.normalizeEmail()) ?: return
        if (!user.isActive()) return

        val now = clock.instant()
        val token = tokenGenerator.generate()
        val expiresAt = now.plus(properties.passwordReset.ttlMinutes.coerceAtLeast(1), ChronoUnit.MINUTES)

        passwordResets.deleteUnused(requireNotNull(user.id))
        passwordResets.save(
            PasswordReset(
                user = user,
                tokenHash = tokenGenerator.hash(token),
                expiresAt = expiresAt,
                createdAt = now
            )
        )
        eventPublisher.publishEvent(PasswordResetRequestedEvent(user.email, token, expiresAt))
    }

    @Transactional
    fun confirmPasswordReset(token: String, newPassword: String) {
        passwordPolicy.validateOrThrow(newPassword)
        val hash = tokenGenerator.hash(token)
        val user = users.lockByResetHash(hash)
        val now = clock.instant()

        if (user == null || !user.isActive() || passwordResets.consume(hash, now) != 1) {
            throw AuthException(HttpStatus.BAD_REQUEST, "Token de redefinição inválido ou expirado.")
        }

        user.changePassword(passwordPolicy.encode(newPassword), now)
        val userId = requireNotNull(user.id)
        passwordResets.deleteUnused(userId)
        sessions.revokeAll(userId, now)
    }
}
