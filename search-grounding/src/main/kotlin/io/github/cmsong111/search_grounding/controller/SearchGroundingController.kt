package io.github.cmsong111.search_grounding.controller

import io.github.cmsong111.search_grounding.dto.GroundedAnswer
import io.github.cmsong111.search_grounding.dto.SpringAiGroundedAnswer
import io.github.cmsong111.search_grounding.service.SearchGroundingService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/search")
class SearchGroundingController(
    private val searchGroundingService: SearchGroundingService
) {

    /**
     * 출처 메타데이터를 포함한 Grounding 검색 답변
     * 예시: GET /api/search/grounded?question=오늘 원달러 환율은?&strict=true
     */
    @GetMapping("/grounded")
    fun grounded(
        @RequestParam question: String,
        @RequestParam(defaultValue = "false") strict: Boolean
    ): ResponseEntity<GroundedAnswer> {
        return ResponseEntity.ok(searchGroundingService.askWithGrounding(question, strict))
    }

    /**
     * Spring AI ChatClient 옵션으로 Grounding 활성화
     * 예시: GET /api/search/chat-client?question=최근 Spring AI 릴리스 소식 알려줘&includeToolInvocations=true
     */
    @GetMapping("/chat-client")
    fun chatClient(
        @RequestParam question: String,
        @RequestParam(defaultValue = "false") includeToolInvocations: Boolean
    ): ResponseEntity<SpringAiGroundedAnswer> {
        return ResponseEntity.ok(searchGroundingService.askWithChatClient(question, includeToolInvocations))
    }
}
