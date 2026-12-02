package io.miguelsouza.task.auth.controller

import io.miguelsouza.task.auth.service.UserAdministrationService
import io.miguelsouza.task.auth.service.UserProfile
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth/admin/users")
@PreAuthorize("hasRole('ADMIN')")
class AdminUserController(
    private val userAdministrationService: UserAdministrationService
) {
    @GetMapping
    fun listUsers(): ResponseEntity<List<UserProfile>> =
        ResponseEntity.ok(userAdministrationService.listUsers())

    @PatchMapping("/{id}/unblock")
    fun unblockUser(@PathVariable id: Long): ResponseEntity<Void> {
        userAdministrationService.unblockUser(id)
        return ResponseEntity.noContent().build()
    }
}
