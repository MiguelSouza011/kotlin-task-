package io.miguelsouza.task.task.service

import io.miguelsouza.task.auth.repository.UserRepository
import io.miguelsouza.task.shared.exception.ResourceNotFoundException
import io.miguelsouza.task.task.model.Task
import io.miguelsouza.task.task.repository.TaskRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class TaskService(
    private val taskRepository: TaskRepository,
    private val userRepository: UserRepository
) {
    @Transactional
    fun createTask(title: String, description: String, ownerId: Long): TaskResult {
        val owner = userRepository.findById(ownerId)
            .orElseThrow { ResourceNotFoundException(ownerId) }
        val saved = taskRepository.save(
            Task(
                title = title.trim(),
                description = description.trim(),
                owner = owner
            )
        )
        return saved.toResult()
    }

    @Transactional(readOnly = true)
    fun listTasks(ownerId: Long): List<TaskResult> =
        taskRepository.findAllByOwner_Id(ownerId).map { it.toResult() }

    @Transactional
    fun deleteTask(id: Long, ownerId: Long) {
        val task = findOwnedTaskOrThrow(id, ownerId)
        taskRepository.delete(task)
    }

    @Transactional
    fun completeTask(id: Long, ownerId: Long): TaskResult {
        val task = findOwnedTaskOrThrow(id, ownerId)
        task.complete()
        return taskRepository.save(task).toResult()
    }

    private fun findOwnedTaskOrThrow(id: Long, ownerId: Long): Task =
        taskRepository.findByIdAndOwner_Id(id, ownerId)
            ?: throw ResourceNotFoundException(id)
}
