package io.miguelsouza.task.auth.security

import io.miguelsouza.task.shared.web.ApiError
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.stereotype.Component
import tools.jackson.databind.ObjectMapper
import java.time.Clock

@Component
class JsonAccessDeniedHandler(
    private val objectMapper: ObjectMapper,
    private val clock: Clock
) : AccessDeniedHandler {
    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: AccessDeniedException
    ) {
        val status = HttpStatus.FORBIDDEN
        val payload = ApiError.of(
            status = status,
            message = "Acesso não autorizado.",
            path = request.requestURI,
            timestamp = clock.instant()
        )
        response.status = status.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = Charsets.UTF_8.name()
        response.writer.write(objectMapper.writeValueAsString(payload))
    }
}
