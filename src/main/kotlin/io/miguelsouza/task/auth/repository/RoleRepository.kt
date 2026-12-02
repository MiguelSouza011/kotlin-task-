package io.miguelsouza.task.auth.repository

import io.miguelsouza.task.auth.domain.model.Role
import org.springframework.data.jpa.repository.JpaRepository

interface RoleRepository : JpaRepository<Role, Long> {
    fun findByName(name: String): Role?
}
