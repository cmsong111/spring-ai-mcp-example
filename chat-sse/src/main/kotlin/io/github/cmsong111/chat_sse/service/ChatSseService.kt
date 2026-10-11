package io.github.cmsong111.chat_sse.service

import org.springframework.ai.chat.client.ChatClient
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux

@Service
class ChatSseService(
    private val chatClient: ChatClient
) {

    /**
     * 기본 실시간 스트리밍 채팅 (Server-Sent Events)
     */
    fun streamChat(message: String): Flux<String> {
        return chatClient.prompt()
            .user(message)
            .stream()
            .content()
    }

    /**
     * 대화 ID(conversationId)를 지정하여 멀티턴 대화 맥락(ChatMemory)을 유지하는 실시간 스트리밍
     */
    fun streamChatWithConversation(conversationId: String, message: String): Flux<String> {
        return chatClient.prompt()
            .user(message)
            .advisors { advisorSpec ->
                advisorSpec.param("chat_memory_conversation_id", conversationId)
            }
            .stream()
            .content()
    }
}
