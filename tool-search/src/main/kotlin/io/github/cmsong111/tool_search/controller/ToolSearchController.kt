package io.github.cmsong111.tool_search.controller

import io.github.cmsong111.tool_search.dto.ComparisonResult
import io.github.cmsong111.tool_search.dto.ToolSearchResult
import io.github.cmsong111.tool_search.service.ToolSearchService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/tool-search")
class ToolSearchController(
    private val toolSearchService: ToolSearchService
) {

    /**
     * 정적 도구 등록 방식
     * 예시: GET /api/tool-search/static?question=운송장 4021-5678-0002 어디쯤이야?
     */
    @GetMapping("/static")
    fun static(@RequestParam question: String): ResponseEntity<ToolSearchResult> =
        ResponseEntity.ok(toolSearchService.askStatic(question))

    /**
     * 동적 도구 검색 방식
     * 예시: GET /api/tool-search/dynamic?question=운송장 4021-5678-0002 어디쯤이야?&sessionId=user-1
     */
    @GetMapping("/dynamic")
    fun dynamic(
        @RequestParam question: String,
        @RequestParam(required = false) sessionId: String?
    ): ResponseEntity<ToolSearchResult> =
        ResponseEntity.ok(
            if (sessionId.isNullOrBlank()) toolSearchService.askDynamic(question)
            else toolSearchService.askDynamic(question, sessionId)
        )

    /**
     * 같은 질문으로 두 방식을 연속 실행해 토큰 사용량 비교
     * 예시: GET /api/tool-search/compare?question=운송장 4021-5678-0002 어디쯤이야?
     */
    @GetMapping("/compare")
    fun compare(@RequestParam question: String): ResponseEntity<ComparisonResult> =
        ResponseEntity.ok(toolSearchService.compare(question))
}
