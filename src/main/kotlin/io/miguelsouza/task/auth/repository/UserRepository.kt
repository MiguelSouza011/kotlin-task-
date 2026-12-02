package io.miguelsouza.task.auth.repository

import io.miguelsouza.task.auth.domain.model.User
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface UserRepository : JpaRepository<User, Long> {
    @EntityGraph(attributePaths = ["roles"])
    @Query("select distinct u from User u order by u.id")
    fun findAllWithRoles(): List<User>

    @EntityGraph(attributePaths = ["roles"])
    @Query("select u from User u where u.id = :id")
    fun findWithRolesById(@Param("id") id: Long): User?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where lower(trim(u.email)) = :email")
    fun lockByEmail(@Param("email") email: String): User?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    fun lockById(@Param("id") id: Long): User?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = (select v.user.id from EmailVerification v where v.tokenHash = :hash)")
    fun lockByVerificationHash(@Param("hash") hash: String): User?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = (select r.user.id from PasswordReset r where r.tokenHash = :hash)")
    fun lockByResetHash(@Param("hash") hash: String): User?

    @Query("select count(u) > 0 from User u where lower(trim(u.email)) = :email")
    fun emailExists(@Param("email") email: String): Boolean
}
