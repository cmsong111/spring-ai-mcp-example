package io.github.cmsong111.chat_memory_redis.service

import io.github.cmsong111.chat_memory_redis.config.ChatMemoryProperties
import io.github.cmsong111.chat_memory_redis.dto.ChatReply
import io.github.cmsong111.chat_memory_redis.dto.HistoryMessage
import org.slf4j.LoggerFactory
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.chat.memory.ChatMemoryRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux

@Service
class ChatMemoryService(
    private val chatClient: ChatClient,
    private val chatMemory: ChatMemory,
    private val chatMemoryRepository: ChatMemoryRepository,
    private val chatMemoryProperties: ChatMemoryProperties
) {

    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * conversationId 단위로 대화 맥락을 유지하는 동기 호출
     *
     * `ChatMemory.CONVERSATION_ID` 파라미터로 세션을 구분합니다. 같은 ID끼리만 이전 대화가 공유됩니다.
     */
    fun chat(conversationId: String, message: String): ChatReply {
        val reply = chatClient.prompt()
            .user(message)
            .advisors { it.param(ChatMemory.CONVERSATION_ID, conversationId) }
            .call()
            .content() ?: ""

        val stored = chatMemory.get(conversationId).size
        log.debug("[{}] 저장된 메시지 수: {}/{}", conversationId, stored, chatMemoryProperties.maxMessages)

        return ChatReply(
            conversationId = conversationId,
            reply = reply,
            storedMessages = stored,
            maxMessages = chatMemoryProperties.maxMessages
        )
    }

    /**
     * conversationId 단위로 대화 맥락을 유지하는 스트리밍 호출 (SSE)
     *
     * 스트림이 끝나면 MessageChatMemoryAdvisor가 조각난 응답을 합쳐 하나의 ASSISTANT 메시지로 저장합니다.
     */
    fun stream(conversationId: String, message: String): Flux<String> {
        return chatClient.prompt()
            .user(message)
            .advisors { it.param(ChatMemory.CONVERSATION_ID, conversationId) }
            .stream()
            .content()
    }

    /**
     * 대화 이력 조회 (슬라이딩 윈도우로 정리된 이후의 메시지)
     */
    fun history(conversationId: String): List<HistoryMessage> {
        return chatMemory.get(conversationId).map { HistoryMessage.from(it) }
    }

    /**
     * 저장된 모든 conversationId 목록
     */
    fun conversationIds(): List<String> {
        return chatMemoryRepository.findConversationIds()
    }

    /**
     * 대화 이력 삭제 (세션 초기화)
     */
    fun clear(conversationId: String) {
        chatMemory.clear(conversationId)
        log.debug("[{}] 대화 이력 삭제", conversationId)
    }
}
