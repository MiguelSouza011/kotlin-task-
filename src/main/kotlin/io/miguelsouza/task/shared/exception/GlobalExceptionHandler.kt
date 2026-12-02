package io.miguelsouza.task.shared.exception

import io.miguelsouza.task.shared.web.ApiError
import jakarta.servlet.http.HttpServletRequest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Clock

@RestControllerAdvice
class GlobalExceptionHandler(
    private val clock: Clock
) {
    @ExceptionHandler(ApiException::class)
    fun handleApiException(exception: ApiException, request: HttpServletRequest): ResponseEntity<ApiError> =
        buildError(exception.status, exception.message, request)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(exception: MethodArgumentNotValidException, request: HttpServletRequest): ResponseEntity<ApiError> {
        val details = exception.bindingResult.fieldErrors.map {
            "${it.field}: ${it.defaultMessage ?: "valor inválido"}"
        }
        return buildError(HttpStatus.BAD_REQUEST, "Revise os dados enviados.", request, details)
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableBody(request: HttpServletRequest): ResponseEntity<ApiError> =
        buildError(HttpStatus.BAD_REQUEST, "O corpo da requisição está ausente ou inválido.", request)

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleConflict(request: HttpServletRequest): ResponseEntity<ApiError> =
        buildError(HttpStatus.CONFLICT, "Os dados conflitam com um registro existente.", request)

    private fun buildError(
        status: HttpStatus,
        message: String,
        request: HttpServletRequest,
        details: List<String> = emptyList()
    ): ResponseEntity<ApiError> = ResponseEntity.status(status).body(
        ApiError.of(
            status = status,
            message = message,
            path = request.requestURI,
            timestamp = clock.instant(),
            details = details
        )
    )
}
