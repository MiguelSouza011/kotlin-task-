package io.miguelsouza.task.auth.controller

import io.miguelsouza.task.auth.domain.policy.PasswordPolicy
import io.miguelsouza.task.shared.validation.Utf8MaxBytes
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class RegisterRequest(
    @field:NotBlank @field:Size(max = 100) val name: String,
    @field:NotBlank @field:Email @field:Size(max = 191) val email: String,
    @field:NotBlank
    @field:Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_UTF8_BYTES)
    @field:Utf8MaxBytes(PasswordPolicy.MAX_UTF8_BYTES)
    val password: String
)

data class LoginRequest(
    @field:NotBlank @field:Email @field:Size(max = 191) val email: String,
    @field:NotBlank @field:Size(max = PasswordPolicy.MAX_UTF8_BYTES) val password: String
)

data class VerifyEmailRequest(
    @field:NotBlank @field:Size(max = 128) val token: String
)

data class EmailVerificationRequest(
    @field:NotBlank @field:Email @field:Size(max = 191) val email: String
)

data class PasswordResetRequest(
    @field:NotBlank @field:Email @field:Size(max = 191) val email: String
)

data class PasswordResetConfirmRequest(
    @field:NotBlank @field:Size(max = 128) val token: String,
    @field:NotBlank
    @field:Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_UTF8_BYTES)
    @field:Utf8MaxBytes(PasswordPolicy.MAX_UTF8_BYTES)
    val newPassword: String
)
