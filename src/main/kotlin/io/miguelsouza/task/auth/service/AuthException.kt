package io.miguelsouza.task.auth.service

import io.miguelsouza.task.shared.exception.ApiException
import org.springframework.http.HttpStatus

class AuthException(
    status: HttpStatus,
    message: String
) : ApiException(status, message)
