package io.miguelsouza.task.task.service

import io.miguelsouza.task.task.model.Task

data class TaskResult(
    val id: Long,
    val title: String,
    val description: String,
    val completed: Boolean
)

internal fun Task.toResult(): TaskResult = TaskResult(
    id = requireNotNull(id),
    title = title,
    description = description,
    completed = completed
)
