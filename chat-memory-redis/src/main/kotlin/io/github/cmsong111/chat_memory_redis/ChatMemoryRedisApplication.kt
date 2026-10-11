package io.github.cmsong111.chat_memory_redis

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class ChatMemoryRedisApplication

fun main(args: Array<String>) {
    runApplication<ChatMemoryRedisApplication>(*args)
}
