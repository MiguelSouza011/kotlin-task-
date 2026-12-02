package io.miguelsouza.task.auth.security

import io.miguelsouza.task.shared.web.ApiError
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.stereotype.Component
import tools.jackson.databind.ObjectMapper
import java.time.Clock

@Component
class JsonAuthenticationEntryPoint(
    private val objectMapper: ObjectMapper,
    private val clock: Clock
) : AuthenticationEntryPoint {
    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException
    ) {
        val status = HttpStatus.UNAUTHORIZED
        val payload = ApiError.of(
            status = status,
            message = "Autenticação necessária.",
            path = request.requestURI,
            timestamp = clock.instant()
        )
        response.status = status.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = Charsets.UTF_8.name()
        response.writer.write(objectMapper.writeValueAsString(payload))
    }
}
