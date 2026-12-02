package io.miguelsouza.task.task.controller

import io.miguelsouza.task.task.service.TaskResult

data class TaskResponse(
    val id: Long,
    val title: String,
    val description: String,
    val completed: Boolean
)

internal fun TaskResult.toResponse(): TaskResponse = TaskResponse(
    id = id,
    title = title,
    description = description,
    completed = completed
)
