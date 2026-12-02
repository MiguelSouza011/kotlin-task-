package io.miguelsouza.task.auth.security

import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

class AuthPrincipal(
    val userId: Long,
    val sessionId: Long,
    val name: String,
    private val email: String,
    roleNames: Collection<String>
) : UserDetails {
    private val grantedAuthorities = roleNames.map(::SimpleGrantedAuthority)

    override fun getAuthorities(): Collection<GrantedAuthority> = grantedAuthorities
    override fun getPassword(): String = ""
    override fun getUsername(): String = email
    override fun isAccountNonExpired(): Boolean = true
    override fun isAccountNonLocked(): Boolean = true
    override fun isCredentialsNonExpired(): Boolean = true
    override fun isEnabled(): Boolean = true
}
