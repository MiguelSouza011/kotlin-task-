package io.miguelsouza.task.auth.config

import io.miguelsouza.task.auth.domain.policy.PasswordPolicy
import io.miguelsouza.task.auth.service.UserAdministrationService
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration
@EnableAsync
@EnableConfigurationProperties(AuthProperties::class)
class AuthConfiguration {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder(12)

    @Bean
    fun adminAccountBootstrap(
        userAdministrationService: UserAdministrationService,
        passwordPolicy: PasswordPolicy,
        properties: AuthProperties
    ) = ApplicationRunner {
        val email = properties.bootstrapAdmin.email
        val password = properties.bootstrapAdmin.password
        if (email.isBlank() && password.isBlank()) return@ApplicationRunner

        require(email.isNotBlank() && passwordPolicy.isValid(password)) {
            "Defina AUTH_BOOTSTRAP_ADMIN_EMAIL e AUTH_BOOTSTRAP_ADMIN_PASSWORD " +
                "(mínimo ${PasswordPolicy.MIN_LENGTH} caracteres, máximo ${PasswordPolicy.MAX_UTF8_BYTES} bytes) " +
                "para provisionar o administrador."
        }
        userAdministrationService.ensureAdminAccount(email, password)
    }
}
