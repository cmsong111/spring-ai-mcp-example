package io.github.cmsong111.chat_memory_redis.dto

/**
 * 대화 응답 + 현재 대화 메모리에 저장된 메시지 수
 */
data class ChatReply(
    val conversationId: String,
    val reply: String,
    val storedMessages: Int,
    val maxMessages: Int
)
