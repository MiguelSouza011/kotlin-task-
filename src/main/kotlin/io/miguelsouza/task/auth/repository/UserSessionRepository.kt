package io.miguelsouza.task.auth.repository

import io.miguelsouza.task.auth.domain.model.UserSession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

interface UserSessionRepository : JpaRepository<UserSession, Long> {
    @Query(
        """select distinct s from UserSession s
            join fetch s.user u left join fetch u.roles
            where s.tokenHash = :tokenHash and s.revokedAt is null and s.expiresAt > :now"""
    )
    fun findValidSession(@Param("tokenHash") tokenHash: String, @Param("now") now: Instant): UserSession?

    @Modifying
    @Query("update UserSession s set s.lastActivityAt = :now where s.id = :id and s.revokedAt is null and s.expiresAt > :now")
    @Transactional
    fun touch(@Param("id") id: Long, @Param("now") now: Instant): Int

    @Modifying
    @Query("update UserSession s set s.revokedAt = :now where s.id = :id and s.user.id = :userId and s.revokedAt is null")
    fun revoke(@Param("id") id: Long, @Param("userId") userId: Long, @Param("now") now: Instant): Int

    @Modifying
    @Query("update UserSession s set s.revokedAt = :now where s.user.id = :userId and s.revokedAt is null")
    fun revokeAll(@Param("userId") userId: Long, @Param("now") now: Instant): Int
}
