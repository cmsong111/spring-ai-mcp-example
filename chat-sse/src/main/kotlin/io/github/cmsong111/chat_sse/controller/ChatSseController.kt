package io.github.cmsong111.chat_sse.controller

import io.github.cmsong111.chat_sse.service.ChatSseService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import reactor.core.publisher.Flux
import java.time.Duration

@RestController
@RequestMapping("/api/chat")
class ChatSseController(
    private val chatSseService: ChatSseService
) {

    /**
     * 실시간 SSE(Server-Sent Events) 스트리밍 엔드포인트 (Flux 반환 방식)
     *
     * - Spring MVC는 `Flux`를 반환하면 각 요소를 SSE 이벤트(`data:`)로 변환해 전송합니다.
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

    /**
     * 비교용 SSE 엔드포인트 (SseEmitter 방식)
     *
     * - Reactor 의존 없이 MVC 전통 방식으로 이벤트를 직접 밀어 넣습니다.
     * - 구독(Disposable)과 연결 수명을 직접 연결해야 합니다:
     *   전송 실패(IOException), 타임아웃, 오류 시 구독을 해제하여 업스트림 호출을 취소합니다.
     * - 예시: GET /api/chat/emitter?message=안녕하세요&conversationId=session-1
     */
    @GetMapping(value = ["/emitter"], produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun streamChatWithEmitter(
        @RequestParam message: String,
        @RequestParam(required = false) conversationId: String?
    ): SseEmitter {
        val emitter = SseEmitter(EMITTER_TIMEOUT.toMillis())

        val flux = if (!conversationId.isNullOrBlank()) {
            chatSseService.streamChatWithConversation(conversationId, message)
        } else {
            chatSseService.streamChat(message)
        }

        val subscription = flux
            // 클라이언트가 떠나 send()가 IOException을 던지면 Reactor가 업스트림을 취소하고 onError로 전달합니다.
            .doOnNext { token -> emitter.send(SseEmitter.event().data(token)) }
            .subscribe(
                { },
                { error -> emitter.completeWithError(error) },
                { emitter.complete() }
            )

        emitter.onTimeout { subscription.dispose() }
        emitter.onError { subscription.dispose() }
        emitter.onCompletion { subscription.dispose() }

        return emitter
    }

    companion object {
        private val EMITTER_TIMEOUT: Duration = Duration.ofMinutes(3)
    }
}
