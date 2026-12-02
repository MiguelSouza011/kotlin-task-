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
@Table(name = "sessao_usuario")
class UserSession(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sessao")
    var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    var user: User,

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    var tokenHash: String,

    @Column(name = "ip_endereco", nullable = false, length = 45)
    var ipAddress: String,

    @Column(name = "user_agent", length = 512)
    var userAgent: String? = null,

    @Column(name = "expira_em", nullable = false)
    var expiresAt: Instant,

    @Column(name = "criado_em", nullable = false)
    var createdAt: Instant,

    @Column(name = "ultima_atividade", nullable = false)
    var lastActivityAt: Instant,

    @Column(name = "revogado_em")
    var revokedAt: Instant? = null
) {
    fun needsActivityTouch(now: Instant, minIntervalSeconds: Long): Boolean {
        if (minIntervalSeconds <= 0) return true
        return !lastActivityAt.isAfter(now.minusSeconds(minIntervalSeconds))
    }
}
