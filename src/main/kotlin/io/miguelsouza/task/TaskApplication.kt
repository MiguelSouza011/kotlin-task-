package io.miguelsouza.task

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration

@SpringBootApplication(exclude = [UserDetailsServiceAutoConfiguration::class])
class TaskApplication

fun main(args: Array<String>) {
	runApplication<TaskApplication>(*args)
}
