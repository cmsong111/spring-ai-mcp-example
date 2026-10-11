package io.github.cmsong111.chat_memory_redis.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 대화 메모리 슬라이딩 윈도우 설정 (app.chat-memory.*)
 */
@ConfigurationProperties(prefix = "app.chat-memory")
data class ChatMemoryProperties(
    /** 대화별로 유지할 최대 메시지 수 (USER + ASSISTANT 합산, SYSTEM 메시지는 별도 보존) */
    val maxMessages: Int = 10
)
