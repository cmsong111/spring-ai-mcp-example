package io.github.cmsong111.image_generation

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.core.task.TaskExecutor
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor

@EnableAsync
@SpringBootApplication
class ImageGenerationApplication {

    /**
     * 이미지 생성 전용 스레드 풀
     *
     * 이미지 생성은 수 초~수십 초가 걸리므로 HTTP 요청 스레드와 분리된 풀에서 처리합니다.
     */
    @Bean
    fun imageGenerationExecutor(): TaskExecutor {
        return ThreadPoolTaskExecutor().apply {
            corePoolSize = 2
            maxPoolSize = 4
            queueCapacity = 50
            setThreadNamePrefix("image-gen-")
            initialize()
        }
    }
}

fun main(args: Array<String>) {
    runApplication<ImageGenerationApplication>(*args)
}
