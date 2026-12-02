package io.miguelsouza.task.auth.domain.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "tentativa_login")
class LoginAttempt(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tentativa")
    var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario")
    var user: User? = null,

    @Column(name = "email", nullable = false, length = 191)
    var email: String,

    @Column(name = "ip_endereco", nullable = false, length = 45)
    var ipAddress: String,

    @Column(name = "sucesso", nullable = false)
    var successful: Boolean,

    @Column(name = "data_tentativa", nullable = false)
    var attemptedAt: Instant
)
