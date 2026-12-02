package io.miguelsouza.task.task.controller

import io.miguelsouza.task.auth.security.AuthPrincipal
import io.miguelsouza.task.task.service.TaskService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/tasks")
class TaskController(
    private val taskService: TaskService
) {
    @PostMapping
    fun createTask(
        @Valid @RequestBody request: CreateTaskRequest,
        @AuthenticationPrincipal principal: AuthPrincipal
    ): ResponseEntity<TaskResponse> {
        val created = taskService.createTask(request.title, request.description, principal.userId)
        return ResponseEntity.status(HttpStatus.CREATED).body(created.toResponse())
    }

    @GetMapping
    fun listTasks(@AuthenticationPrincipal principal: AuthPrincipal): ResponseEntity<List<TaskResponse>> =
        ResponseEntity.ok(taskService.listTasks(principal.userId).map { it.toResponse() })

    @DeleteMapping("/{id}")
    fun deleteTask(@PathVariable id: Long, @AuthenticationPrincipal principal: AuthPrincipal): ResponseEntity<Void> {
        taskService.deleteTask(id, principal.userId)
        return ResponseEntity.noContent().build()
    }

    @PatchMapping("/{id}/complete")
    fun completeTask(
        @PathVariable id: Long,
        @AuthenticationPrincipal principal: AuthPrincipal
    ): ResponseEntity<TaskResponse> =
        ResponseEntity.ok(taskService.completeTask(id, principal.userId).toResponse())
}
