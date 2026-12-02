package io.miguelsouza.task.auth.repository

import io.miguelsouza.task.auth.domain.model.PasswordReset
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface PasswordResetRepository : JpaRepository<PasswordReset, Long> {
    @Modifying
    @Query("update PasswordReset r set r.usedAt = :now where r.tokenHash = :hash and r.usedAt is null and r.expiresAt > :now")
    fun consume(@Param("hash") hash: String, @Param("now") now: Instant): Int

    @Modifying
    @Query("delete from PasswordReset r where r.user.id = :userId and r.usedAt is null")
    fun deleteUnused(@Param("userId") userId: Long)
}
