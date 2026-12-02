package io.miguelsouza.task.auth.service

import io.miguelsouza.task.auth.config.AuthProperties
import io.miguelsouza.task.auth.domain.event.EmailVerificationRequestedEvent
import io.miguelsouza.task.auth.domain.model.EmailVerification
import io.miguelsouza.task.auth.domain.model.Role
import io.miguelsouza.task.auth.domain.model.User
import io.miguelsouza.task.auth.domain.model.UserStatus
import io.miguelsouza.task.auth.domain.policy.PasswordPolicy
import io.miguelsouza.task.auth.repository.EmailVerificationRepository
import io.miguelsouza.task.auth.repository.RoleRepository
import io.miguelsouza.task.auth.repository.UserRepository
import io.miguelsouza.task.auth.security.TokenGenerator
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class RegistrationService(
    private val users: UserRepository,
    private val roles: RoleRepository,
    private val emailVerifications: EmailVerificationRepository,
    private val passwordPolicy: PasswordPolicy,
    private val tokenGenerator: TokenGenerator,
    private val mailEvents: AuthMailEventListener,
    private val eventPublisher: ApplicationEventPublisher,
    private val properties: AuthProperties,
    private val clock: Clock
) {
    @Transactional
    fun register(name: String, rawEmail: String, rawPassword: String): RegistrationResult {
        val email = rawEmail.normalizeEmail()
        passwordPolicy.validateOrThrow(rawPassword)
        mailEvents.ensureAvailable()

        if (users.emailExists(email)) {
            throw AuthException(HttpStatus.CONFLICT, "Já existe uma conta para este e-mail.")
        }

        val now = clock.instant()
        val userRole = roles.findByName(Role.ROLE_USER)
            ?: error("Papel ${Role.ROLE_USER} não foi provisionado pela migration do banco.")

        val user = users.save(
            User(
                name = name.trim(),
                email = email,
                passwordHash = passwordPolicy.encode(rawPassword),
                status = UserStatus.PENDING_VERIFICATION,
                createdAt = now,
                updatedAt = now,
                roles = mutableSetOf(userRole)
            )
        )

        issueVerification(user, now)
        return RegistrationResult(requireNotNull(user.id), email, user.status.name)
    }

    @Transactional
    fun verifyEmail(token: String) {
        val hash = tokenGenerator.hash(token)
        val user = users.lockByVerificationHash(hash)
        val now = clock.instant()

        if (user == null || !user.isPendingVerification() || emailVerifications.consume(hash, now) != 1) {
            throw AuthException(HttpStatus.BAD_REQUEST, "Token de verificação inválido ou expirado.")
        }

        user.activate(now)
        emailVerifications.deleteUnused(requireNotNull(user.id))
    }

    @Transactional
    fun requestEmailVerification(rawEmail: String) {
        mailEvents.ensureAvailable()
        val user = users.lockByEmail(rawEmail.normalizeEmail()) ?: return
        if (!user.isPendingVerification()) return

        emailVerifications.deleteUnused(requireNotNull(user.id))
        issueVerification(user, clock.instant())
    }

    private fun issueVerification(user: User, now: Instant) {
        val token = tokenGenerator.generate()
        val expiresAt = now.plus(properties.emailVerification.ttlHours.coerceAtLeast(1), ChronoUnit.HOURS)
        emailVerifications.save(
            EmailVerification(
                user = user,
                tokenHash = tokenGenerator.hash(token),
                expiresAt = expiresAt,
                createdAt = now
            )
        )
        eventPublisher.publishEvent(EmailVerificationRequestedEvent(user.email, token, expiresAt))
    }
}
