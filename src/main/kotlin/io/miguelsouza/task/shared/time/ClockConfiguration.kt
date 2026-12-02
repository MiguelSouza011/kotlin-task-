package io.miguelsouza.task.shared.time

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class ClockConfiguration {
    @Bean
    fun utcClock(): Clock = Clock.systemUTC()
}
