package io.github.cmsong111.rag_pgvector.controller

import io.github.cmsong111.rag_pgvector.dto.AskRequest
import io.github.cmsong111.rag_pgvector.dto.AskResponse
import io.github.cmsong111.rag_pgvector.dto.DocumentRequest
import io.github.cmsong111.rag_pgvector.dto.SearchResult
import io.github.cmsong111.rag_pgvector.service.RagService
import io.github.cmsong111.rag_pgvector.service.SampleDocuments
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/rag")
class RagController(
    private val ragService: RagService
) {

    /**
     * 문서 적재
     * 예시: POST /api/rag/documents [{ "text": "...", "metadata": { "department": "HR" } }]
     */
    @PostMapping("/documents")
    fun addDocuments(@RequestBody requests: List<DocumentRequest>): ResponseEntity<Map<String, Any>> {
        val ids = ragService.addDocuments(requests)
        return ResponseEntity.ok(mapOf("count" to ids.size, "ids" to ids))
    }

    /**
     * 실습용 샘플 사내 규정 문서 적재
     * 예시: POST /api/rag/documents/sample
     */
    @PostMapping("/documents/sample")
    fun addSampleDocuments(): ResponseEntity<Map<String, Any>> {
        val ids = ragService.addDocuments(SampleDocuments.ALL)
        return ResponseEntity.ok(mapOf("count" to ids.size, "ids" to ids))
    }

    /**
     * 유사도 검색 (LLM 호출 없이 검색 결과만 확인)
     * 예시: GET /api/rag/search?query=연차 이월&topK=3&similarityThreshold=0.5&filterExpression=department == 'HR'
     */
    @GetMapping("/search")
    fun search(
        @RequestParam query: String,
        @RequestParam(defaultValue = "3") topK: Int,
        @RequestParam(defaultValue = "0.5") similarityThreshold: Double,
        @RequestParam(required = false) filterExpression: String?,
    ): ResponseEntity<List<SearchResult>> {
        val request = AskRequest(query, topK, similarityThreshold, filterExpression)
        return ResponseEntity.ok(ragService.search(request))
    }

    /**
     * RAG 질의응답 (QuestionAnswerAdvisor)
     * 예시: POST /api/rag/ask { "question": "남은 연차는 내년에 쓸 수 있나요?", "filterExpression": "department == 'HR'" }
     */
    @PostMapping("/ask")
    fun ask(@RequestBody request: AskRequest): ResponseEntity<AskResponse> {
        return ResponseEntity.ok(ragService.ask(request))
    }

    /**
     * 메타데이터 필터로 문서 삭제 (문서 갱신 시 재색인 용도)
     * 예시: DELETE /api/rag/documents?filterExpression=file_name == 'expense-policy.pdf'
     */
    @DeleteMapping("/documents")
    fun deleteDocuments(@RequestParam filterExpression: String): ResponseEntity<Void> {
        ragService.deleteByFilter(filterExpression)
        return ResponseEntity.noContent().build()
    }
}
