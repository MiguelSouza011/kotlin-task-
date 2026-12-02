package io.miguelsouza.task.auth.domain.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinTable
import jakarta.persistence.ManyToMany
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "usuario")
class User(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    var id: Long? = null,

    @Column(name = "nome", nullable = false, length = 100)
    var name: String,

    @Column(name = "email", nullable = false, unique = true, length = 191)
    var email: String,

    @Column(name = "senha_hash", nullable = false, length = 255)
    var passwordHash: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    var status: UserStatus = UserStatus.PENDING_VERIFICATION,

    @Column(name = "criado_em", nullable = false)
    var createdAt: Instant,

    @Column(name = "atualizado_em", nullable = false)
    var updatedAt: Instant,

    @Column(name = "desbloqueado_em")
    var unblockedAt: Instant? = null,

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "usuario_papel",
        joinColumns = [JoinColumn(name = "id_usuario")],
        inverseJoinColumns = [JoinColumn(name = "id_papel")]
    )
    var roles: MutableSet<Role> = mutableSetOf()
) {
    fun isActive(): Boolean = status == UserStatus.ACTIVE

    fun isPendingVerification(): Boolean = status == UserStatus.PENDING_VERIFICATION

    fun isBlocked(): Boolean = status == UserStatus.BLOCKED

    fun hasRole(roleName: String): Boolean = roles.any { it.name == roleName }

    fun roleNames(): List<String> = roles.map { it.name }.sorted()

    fun activate(now: Instant) {
        status = UserStatus.ACTIVE
        updatedAt = now
    }

    fun block(now: Instant) {
        status = UserStatus.BLOCKED
        updatedAt = now
    }

    fun unblock(now: Instant) {
        if (isBlocked()) {
            status = UserStatus.ACTIVE
            unblockedAt = now
            updatedAt = now
        }
    }

    fun changePassword(newPasswordHash: String, now: Instant) {
        passwordHash = newPasswordHash
        updatedAt = now
    }
}
