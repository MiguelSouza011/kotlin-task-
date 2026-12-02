package io.miguelsouza.task.auth.service

import io.miguelsouza.task.auth.config.AuthProperties
import io.miguelsouza.task.auth.domain.model.UserSession
import io.miguelsouza.task.auth.domain.policy.LoginProtectionPolicy
import io.miguelsouza.task.auth.domain.policy.PasswordPolicy
import io.miguelsouza.task.auth.repository.UserRepository
import io.miguelsouza.task.auth.repository.UserSessionRepository
import io.miguelsouza.task.auth.security.TokenGenerator
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.temporal.ChronoUnit

@Service
class AuthenticationService(
    private val users: UserRepository,
    private val sessions: UserSessionRepository,
    private val passwordPolicy: PasswordPolicy,
    private val loginProtectionPolicy: LoginProtectionPolicy,
    private val tokenGenerator: TokenGenerator,
    private val properties: AuthProperties,
    private val clock: Clock
) {
    companion object {
        private const val MAX_IP_LENGTH = 45
        private const val MAX_USER_AGENT_LENGTH = 512
        private const val TOKEN_TYPE = "Bearer"
    }

    private val unknownUserPasswordHash = passwordPolicy.encode(tokenGenerator.generate())

    @Transactional(noRollbackFor = [AuthException::class])
    fun login(rawEmail: String, rawPassword: String, ipAddress: String, userAgent: String?): LoginResult {
        val email = rawEmail.normalizeEmail()
        val normalizedIp = ipAddress.take(MAX_IP_LENGTH)
        val user = users.lockByEmail(email)
        val validPassword = passwordPolicy.matchesSafely(rawPassword, user?.passwordHash ?: unknownUserPasswordHash)
        val successful = validPassword && user != null && user.isActive()
        val now = clock.instant()

        loginProtectionPolicy.recordAndEnforce(
            user = user,
            email = email,
            ipAddress = normalizedIp,
            successful = successful,
            now = now
        )

        if (!successful) {
            throw AuthException(HttpStatus.UNAUTHORIZED, "E-mail, senha ou situação da conta inválidos.")
        }

        val authenticatedUser = requireNotNull(user)
        val rawToken = tokenGenerator.generate()
        val expiresAt = now.plus(properties.session.ttlHours.coerceAtLeast(1), ChronoUnit.HOURS)
        sessions.save(
            UserSession(
                user = authenticatedUser,
                tokenHash = tokenGenerator.hash(rawToken),
                ipAddress = normalizedIp,
                userAgent = userAgent?.take(MAX_USER_AGENT_LENGTH),
                expiresAt = expiresAt,
                createdAt = now,
                lastActivityAt = now
            )
        )
        return LoginResult(rawToken, TOKEN_TYPE, expiresAt, authenticatedUser.toProfile())
    }

    @Transactional
    fun logout(userId: Long, sessionId: Long) {
        sessions.revoke(sessionId, userId, clock.instant())
    }
}
