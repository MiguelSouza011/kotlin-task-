package io.miguelsouza.task.auth.service

import io.miguelsouza.task.auth.domain.model.Role
import io.miguelsouza.task.auth.domain.model.User
import io.miguelsouza.task.auth.domain.model.UserStatus
import io.miguelsouza.task.auth.domain.policy.PasswordPolicy
import io.miguelsouza.task.auth.repository.RoleRepository
import io.miguelsouza.task.auth.repository.UserRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

@Service
class UserAdministrationService(
    private val users: UserRepository,
    private val roles: RoleRepository,
    private val passwordPolicy: PasswordPolicy,
    private val clock: Clock
) {
    @Transactional(readOnly = true)
    fun getProfile(userId: Long): UserProfile {
        val user = users.findWithRolesById(userId)
            ?: throw AuthException(HttpStatus.NOT_FOUND, "Usuário não encontrado.")
        return user.toProfile()
    }

    @Transactional(readOnly = true)
    fun listUsers(): List<UserProfile> = users.findAllWithRoles().map { it.toProfile() }

    @Transactional
    fun unblockUser(userId: Long) {
        val user = users.lockById(userId)
            ?: throw AuthException(HttpStatus.NOT_FOUND, "Usuário não encontrado.")
        user.unblock(clock.instant())
    }

    @Transactional
    fun ensureAdminAccount(rawEmail: String, rawPassword: String) {
        passwordPolicy.validateOrThrow(rawPassword)
        val email = rawEmail.normalizeEmail()
        val existing = users.lockByEmail(email)
        if (existing != null) {
            check(existing.hasRole(Role.ROLE_ADMIN)) {
                "O e-mail de bootstrap já está associado a uma conta sem o papel administrativo."
            }
            return
        }

        val adminRole = roles.findByName(Role.ROLE_ADMIN)
            ?: error("Papel ${Role.ROLE_ADMIN} não foi provisionado pela migration do banco.")
        val now = clock.instant()
        users.save(
            User(
                name = "Administrador",
                email = email,
                passwordHash = passwordPolicy.encode(rawPassword),
                status = UserStatus.ACTIVE,
                createdAt = now,
                updatedAt = now,
                roles = mutableSetOf(adminRole)
            )
        )
    }
}
