package io.miguelsouza.task.auth.security

import io.miguelsouza.task.auth.config.AuthProperties
import io.miguelsouza.task.auth.repository.UserSessionRepository
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Clock

@Component
class TokenAuthenticationFilter(
    private val sessions: UserSessionRepository,
    private val tokenGenerator: TokenGenerator,
    private val bearerTokenExtractor: BearerTokenExtractor,
    private val properties: AuthProperties,
    private val clock: Clock
) : OncePerRequestFilter() {

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, filterChain: FilterChain) {
        val bearer = bearerTokenExtractor.extract(request)

        if (bearer != null && SecurityContextHolder.getContext().authentication == null) {
            authenticateBearer(bearer)
        }

        filterChain.doFilter(request, response)
    }

    private fun authenticateBearer(bearer: String) {
        val now = clock.instant()
        val session = sessions.findValidSession(tokenGenerator.hash(bearer), now) ?: return
        if (!session.user.isActive()) return

        val sessionId = requireNotNull(session.id)
        if (session.needsActivityTouch(now, properties.session.activityTouchIntervalSeconds)) {
            if (sessions.touch(sessionId, now) != 1) return
        }

        val principal = AuthPrincipal(
            userId = requireNotNull(session.user.id),
            sessionId = sessionId,
            name = session.user.name,
            email = session.user.email,
            roleNames = session.user.roleNames()
        )
        SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken.authenticated(
            principal,
            null,
            principal.authorities
        )
    }
}
