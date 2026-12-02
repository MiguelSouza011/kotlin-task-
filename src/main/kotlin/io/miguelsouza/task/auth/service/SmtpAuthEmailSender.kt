package io.miguelsouza.task.auth.service

import io.miguelsouza.task.auth.config.AuthProperties
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component
import java.time.Instant

@Component
@ConditionalOnProperty(name = ["auth.email.enabled"], havingValue = "true")
class SmtpAuthEmailSender(
    private val mailSender: JavaMailSender,
    private val properties: AuthProperties
) : AuthEmailSender {

    override fun sendVerification(email: String, token: String, expiresAt: Instant) =
        send(email, "Verifique seu e-mail", token, expiresAt, "/auth/verify-email")

    override fun sendPasswordReset(email: String, token: String, expiresAt: Instant) =
        send(email, "Redefinição de senha", token, expiresAt, "/auth/password-reset/confirm")

    private fun send(email: String, subject: String, token: String, expiresAt: Instant, endpoint: String) {
        val message = SimpleMailMessage().apply {
            from = properties.email.from
            setTo(email)
            setSubject(subject)
            text = """
                Use este token uma única vez no endpoint POST $endpoint:

                $token

                Expira em: $expiresAt (UTC).
            """.trimIndent()
        }
        mailSender.send(message)
    }
}