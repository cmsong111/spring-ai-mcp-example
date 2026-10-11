package io.github.cmsong111.chat_memory_redis.controller

import io.github.cmsong111.chat_memory_redis.dto.ChatReply
import io.github.cmsong111.chat_memory_redis.dto.ChatRequest
import io.github.cmsong111.chat_memory_redis.dto.HistoryMessage
import io.github.cmsong111.chat_memory_redis.service.ChatMemoryService
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Flux

@RestController
@RequestMapping("/api/conversations")
class ChatMemoryController(
    private val chatMemoryService: ChatMemoryService
) {

    /**
     * 저장된 대화 세션 목록
     * 예시: GET /api/conversations
     */
    @GetMapping
    fun conversationIds(): List<String> = chatMemoryService.conversationIds()

    /**
     * 멀티턴 대화 (동기)
     * 예시: POST /api/conversations/user-1/messages { "message": "내 이름은 김남주야." }
     */
    @PostMapping("/{conversationId}/messages")
    fun chat(
        @PathVariable conversationId: String,
        @RequestBody request: ChatRequest
    ): ChatReply = chatMemoryService.chat(conversationId, request.message)

    /**
     * 멀티턴 대화 (SSE 스트리밍)
     * 예시: GET /api/conversations/user-1/stream?message=내 이름이 뭐라고?
     */
    @GetMapping(value = ["/{conversationId}/stream"], produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun stream(
        @PathVariable conversationId: String,
        @RequestParam message: String
    ): Flux<String> = chatMemoryService.stream(conversationId, message)

    /**
     * 대화 이력 조회
     * 예시: GET /api/conversations/user-1/messages
     */
    @GetMapping("/{conversationId}/messages")
    fun history(@PathVariable conversationId: String): List<HistoryMessage> =
        chatMemoryService.history(conversationId)

    /**
     * 대화 이력 삭제
     * 예시: DELETE /api/conversations/user-1
     */
    @DeleteMapping("/{conversationId}")
    fun clear(@PathVariable conversationId: String): ResponseEntity<Void> {
        chatMemoryService.clear(conversationId)
        return ResponseEntity.noContent().build()
    }
}
