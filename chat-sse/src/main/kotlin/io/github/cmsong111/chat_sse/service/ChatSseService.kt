package io.github.cmsong111.chat_sse.service

import org.slf4j.LoggerFactory
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.stereotype.Service
import reactor.core.publisher.Flux

@Service
class ChatSseService(
    private val chatClient: ChatClient
) {

    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 기본 실시간 스트리밍 채팅 (Server-Sent Events)
     */
    fun streamChat(message: String): Flux<String> {
        return streamChatWithConversation("default", message)
    }

    /**
     * 대화 ID(conversationId)를 지정하여 멀티턴 대화 맥락(ChatMemory)을 유지하는 실시간 스트리밍
     *
     * 클라이언트가 연결을 끊으면(브라우저 닫기, 새로고침, EventSource.close()) 구독이 취소되고,
     * 취소 신호가 업스트림(Gemini 스트리밍 호출)까지 전파되어 불필요한 토큰 생성이 중단됩니다.
     */
    fun streamChatWithConversation(conversationId: String, message: String): Flux<String> {
        return chatClient.prompt()
            .user(message)
            .advisors { advisorSpec ->
                advisorSpec.param(ChatMemory.CONVERSATION_ID, conversationId)
            }
            .stream()
            .content()
            .doOnSubscribe { log.debug("[{}] 스트리밍 시작", conversationId) }
            .doOnNext { token -> log.debug("[{}] 토큰 발행: {}", conversationId, token) }
            .doOnComplete { log.debug("[{}] 스트리밍 완료", conversationId) }
            .doOnCancel { log.info("[{}] 클라이언트 연결 종료 - 업스트림 스트림 취소", conversationId) }
            .doOnError { e -> log.warn("[{}] 스트리밍 오류: {}", conversationId, e.message) }
    }
}
