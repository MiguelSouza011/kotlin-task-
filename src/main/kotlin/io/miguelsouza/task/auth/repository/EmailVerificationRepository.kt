package io.miguelsouza.task.auth.repository

import io.miguelsouza.task.auth.domain.model.EmailVerification
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface EmailVerificationRepository : JpaRepository<EmailVerification, Long> {
    @Modifying
    @Query("update EmailVerification v set v.verifiedAt = :now where v.tokenHash = :hash and v.verifiedAt is null and v.expiresAt > :now")
    fun consume(@Param("hash") hash: String, @Param("now") now: Instant): Int

    @Modifying
    @Query("delete from EmailVerification v where v.user.id = :userId and v.verifiedAt is null")
    fun deleteUnused(@Param("userId") userId: Long)
}
