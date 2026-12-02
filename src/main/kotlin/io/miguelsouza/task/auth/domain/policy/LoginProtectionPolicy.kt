package io.miguelsouza.task.auth.domain.policy

import io.miguelsouza.task.auth.config.AuthProperties
import io.miguelsouza.task.auth.domain.model.LoginAttempt
import io.miguelsouza.task.auth.domain.model.User
import io.miguelsouza.task.auth.repository.LoginAttemptRepository
import io.miguelsouza.task.auth.repository.UserSessionRepository
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.temporal.ChronoUnit

@Component
class LoginProtectionPolicy(
    private val attempts: LoginAttemptRepository,
    private val sessions: UserSessionRepository,
    private val properties: AuthProperties
) {
    fun recordAndEnforce(
        user: User?,
        email: String,
        ipAddress: String,
        successful: Boolean,
        now: Instant
    ) {
        attempts.save(
            LoginAttempt(
                user = user,
                email = email,
                ipAddress = ipAddress,
                successful = successful,
                attemptedAt = now
            )
        )

        if (successful || user == null || !user.isActive()) return

        val windowStart = now.minus(properties.login.windowMinutes.coerceAtLeast(1), ChronoUnit.MINUTES)
        val latestSuccess = attempts.findLatestSuccessfulAttemptAfter(email, ipAddress, windowStart)
        val effectiveStart = listOfNotNull(windowStart, latestSuccess, user.unblockedAt).max()

        val recentFailures = attempts.countByEmailIgnoreCaseAndIpAddressAndSuccessfulFalseAndAttemptedAtAfter(
            email = email,
            ipAddress = ipAddress,
            after = effectiveStart
        )

        if (recentFailures >= properties.login.maxFailures.coerceAtLeast(1)) {
            user.block(now)
            sessions.revokeAll(requireNotNull(user.id), now)
        }
    }
}
