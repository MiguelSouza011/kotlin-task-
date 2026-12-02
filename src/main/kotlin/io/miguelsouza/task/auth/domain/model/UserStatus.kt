package io.miguelsouza.task.auth.domain.model

enum class UserStatus {
    PENDING_VERIFICATION,
    ACTIVE,
    INACTIVE,
    BLOCKED
}
