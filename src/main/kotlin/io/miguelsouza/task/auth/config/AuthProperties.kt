package io.miguelsouza.task.auth.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "auth")
data class AuthProperties(
    val bootstrapAdmin: BootstrapAdminProperties = BootstrapAdminProperties(),
    val session: SessionProperties = SessionProperties(),
    val login: LoginProperties = LoginProperties(),
    val passwordReset: PasswordResetProperties = PasswordResetProperties(),
    val emailVerification: EmailVerificationProperties = EmailVerificationProperties(),
    val email: EmailProperties = EmailProperties()
) {
    data class BootstrapAdminProperties(
        val email: String = "",
        val password: String = ""
    )

    data class SessionProperties(
        val ttlHours: Long = 24,
        val activityTouchIntervalSeconds: Long = 60
    )

    data class LoginProperties(
        val maxFailures: Long = 5,
        val windowMinutes: Long = 15
    )

    data class PasswordResetProperties(
        val ttlMinutes: Long = 15
    )

    data class EmailVerificationProperties(
        val ttlHours: Long = 24
    )

    data class EmailProperties(
        val from: String = "noreply@localhost",
        val enabled: Boolean = false
    )
}
