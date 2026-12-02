package io.miguelsouza.task.task.repository

import io.miguelsouza.task.task.model.Task
import org.springframework.data.jpa.repository.JpaRepository

interface TaskRepository : JpaRepository<Task, Long> {
    fun findAllByOwner_Id(ownerId: Long): List<Task>
    fun findByIdAndOwner_Id(id: Long, ownerId: Long): Task?
}
