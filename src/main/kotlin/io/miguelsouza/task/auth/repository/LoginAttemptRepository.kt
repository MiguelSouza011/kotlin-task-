package io.miguelsouza.task.auth.repository

import io.miguelsouza.task.auth.domain.model.LoginAttempt
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface LoginAttemptRepository : JpaRepository<LoginAttempt, Long> {
    @Query(
        """select max(a.attemptedAt) from LoginAttempt a
           where lower(a.email) = :email
             and a.ipAddress = :ipAddress
             and a.successful = true
             and a.attemptedAt > :after"""
    )
    fun findLatestSuccessfulAttemptAfter(
        @Param("email") email: String,
        @Param("ipAddress") ipAddress: String,
        @Param("after") after: Instant
    ): Instant?

    fun countByEmailIgnoreCaseAndIpAddressAndSuccessfulFalseAndAttemptedAtAfter(
        email: String,
        ipAddress: String,
        after: Instant
    ): Long
}
