package io.miguelsouza.task.shared.exception

import org.springframework.http.HttpStatus

class ResourceNotFoundException(id: Any) :
    ApiException(HttpStatus.NOT_FOUND, "Recurso não encontrado: $id")
