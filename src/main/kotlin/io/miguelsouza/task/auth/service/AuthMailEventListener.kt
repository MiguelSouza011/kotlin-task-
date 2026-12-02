package io.miguelsouza.task.auth.service

import io.miguelsouza.task.auth.domain.event.EmailVerificationRequestedEvent
import io.miguelsouza.task.auth.domain.event.PasswordResetRequestedEvent
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.http.HttpStatus
import org.springframework.mail.MailException
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

@Component
class AuthMailEventListener(
    private val senders: ObjectProvider<AuthEmailSender>
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun ensureAvailable(): AuthEmailSender = senders.getIfAvailable()
        ?: throw AuthException(HttpStatus.SERVICE_UNAVAILABLE, "O envio de e-mails está desabilitado.")

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onEmailVerificationRequested(event: EmailVerificationRequestedEvent) {
        deliverSafely {
            ensureAvailable().sendVerification(event.email, event.token, event.expiresAt)
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onPasswordResetRequested(event: PasswordResetRequestedEvent) {
        deliverSafely {
            ensureAvailable().sendPasswordReset(event.email, event.token, event.expiresAt)
        }
    }

    private fun deliverSafely(action: () -> Unit) {
        try {
            action()
        } catch (failure: MailException) {
            // A exceção do provedor pode incluir destinatário e conteúdo da mensagem.
            logger.error("Falha de entrega de e-mail de autenticação ({}).", failure.javaClass.simpleName)
        }
    }
}
