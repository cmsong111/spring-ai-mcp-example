package io.github.cmsong111.chat_memory_redis.dto

import org.springframework.ai.chat.messages.Message

/**
 * 대화 이력 조회용 DTO
 */
data class HistoryMessage(
    val type: String,
    val text: String
) {
    companion object {
        fun from(message: Message) = HistoryMessage(
            type = message.messageType.name,
            text = message.text ?: ""
        )
    }
}
