package io.github.cmsong111.chat_sse.controller

import io.github.cmsong111.chat_sse.service.ChatSseService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Flux

@RestController
@RequestMapping("/api/chat")
class ChatSseController(
    private val chatSseService: ChatSseService
) {

    /**
     * 실시간 SSE(Server-Sent Events) 스트리밍 엔드포인트
     *
     * - conversationId를 전달하면 해당 세션의 대화 맥락(ChatMemory)이 기억되어 멀티턴 대화가 가능합니다.
     * - 예시: GET /api/chat/stream?message=안녕하세요&conversationId=session-1
     */
    @GetMapping(value = ["/stream"], produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun streamChat(
        @RequestParam message: String,
        @RequestParam(required = false) conversationId: String?
    ): Flux<String> {
        return if (!conversationId.isNullOrBlank()) {
            chatSseService.streamChatWithConversation(conversationId, message)
        } else {
            chatSseService.streamChat(message)
        }
    }
}
