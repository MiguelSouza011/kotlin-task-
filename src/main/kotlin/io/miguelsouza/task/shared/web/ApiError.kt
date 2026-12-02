package io.miguelsouza.task.shared.web

import org.springframework.http.HttpStatus
import java.time.Instant

data class ApiError(
    val timestamp: Instant,
    val status: Int,
    val error: String,
    val message: String,
    val path: String,
    val details: List<String> = emptyList()
) {
    companion object {
        fun of(
            status: HttpStatus,
            message: String,
            path: String,
            timestamp: Instant,
            details: List<String> = emptyList()
        ): ApiError = ApiError(
            timestamp = timestamp,
            status = status.value(),
            error = status.reasonPhrase,
            message = message,
            path = path,
            details = details
        )
    }
}
