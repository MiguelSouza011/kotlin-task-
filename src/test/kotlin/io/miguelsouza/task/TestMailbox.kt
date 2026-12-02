package io.miguelsouza.task

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSenderImpl
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@TestConfiguration(proxyBeanMethods = false)
class MailTestConfiguration {
    @Bean
    fun testMailbox() = TestMailbox()
}

class TestMailbox : JavaMailSenderImpl() {
    private val messages = ConcurrentHashMap<String, LinkedBlockingQueue<SimpleMailMessage>>()

    override fun send(vararg simpleMessages: SimpleMailMessage) {
        simpleMessages.forEach { message ->
            val recipient = requireNotNull(message.to).single()
            messages.computeIfAbsent(recipient) { LinkedBlockingQueue() }.add(SimpleMailMessage(message))
        }
    }

    fun takeToken(email: String, endpoint: String): String {
        val inbox = messages.computeIfAbsent(email) { LinkedBlockingQueue() }
        val message = checkNotNull(inbox.poll(5, TimeUnit.SECONDS)) { "Expected mail was not delivered" }
        val body = requireNotNull(message.text)
        check(body.contains(endpoint)) { "The mail did not identify the expected endpoint" }
        return body.lineSequence().map(String::trim).single { it.matches(Regex("[A-Za-z0-9_-]{43}")) }
    }
}
