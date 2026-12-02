package io.miguelsouza.task.auth.controller

import io.miguelsouza.task.auth.security.AuthPrincipal
import io.miguelsouza.task.auth.service.AuthenticationService
import io.miguelsouza.task.auth.service.LoginResult
import io.miguelsouza.task.auth.service.PasswordResetService
import io.miguelsouza.task.auth.service.RegistrationResult
import io.miguelsouza.task.auth.service.RegistrationService
import io.miguelsouza.task.auth.service.UserAdministrationService
import io.miguelsouza.task.auth.service.UserProfile
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth")
class AuthController(
    private val registrationService: RegistrationService,
    private val authenticationService: AuthenticationService,
    private val passwordResetService: PasswordResetService,
    private val userAdministrationService: UserAdministrationService
) {
    @PostMapping("/register")
    fun register(@Valid @RequestBody request: RegisterRequest): ResponseEntity<RegistrationResult> =
        ResponseEntity.status(HttpStatus.ACCEPTED)
            .body(registrationService.register(request.name, request.email, request.password))

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest, servletRequest: HttpServletRequest): ResponseEntity<LoginResult> =
        ResponseEntity.ok(
            authenticationService.login(
                rawEmail = request.email,
                rawPassword = request.password,
                ipAddress = servletRequest.remoteAddr ?: "unknown",
                userAgent = servletRequest.getHeader("User-Agent")
            )
        )

    @PostMapping("/verify-email")
    fun verifyEmail(@Valid @RequestBody request: VerifyEmailRequest): ResponseEntity<Void> {
        registrationService.verifyEmail(request.token)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/email-verification/request")
    fun requestEmailVerification(
        @Valid @RequestBody request: EmailVerificationRequest
    ): ResponseEntity<GenericMessageResponse> {
        registrationService.requestEmailVerification(request.email)
        return ResponseEntity.accepted().body(
            GenericMessageResponse("Se a conta precisar de verificação, as instruções serão enviadas.")
        )
    }

    @PostMapping("/password-reset/request")
    fun requestPasswordReset(@Valid @RequestBody request: PasswordResetRequest): ResponseEntity<GenericMessageResponse> {
        passwordResetService.requestPasswordReset(request.email)
        return ResponseEntity.accepted().body(
            GenericMessageResponse("Se a conta existir, as instruções serão enviadas.")
        )
    }

    @PostMapping("/password-reset/confirm")
    fun confirmPasswordReset(@Valid @RequestBody request: PasswordResetConfirmRequest): ResponseEntity<Void> {
        passwordResetService.confirmPasswordReset(request.token, request.newPassword)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal principal: AuthPrincipal): ResponseEntity<UserProfile> =
        ResponseEntity.ok(userAdministrationService.getProfile(principal.userId))

    @PostMapping("/logout")
    fun logout(@AuthenticationPrincipal principal: AuthPrincipal): ResponseEntity<Void> {
        authenticationService.logout(principal.userId, principal.sessionId)
        return ResponseEntity.noContent().build()
    }
}
