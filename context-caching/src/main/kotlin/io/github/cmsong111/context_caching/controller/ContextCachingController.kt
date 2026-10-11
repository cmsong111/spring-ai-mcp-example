package io.github.cmsong111.context_caching.controller

import io.github.cmsong111.context_caching.dto.AnswerResponse
import io.github.cmsong111.context_caching.dto.CacheCreateRequest
import io.github.cmsong111.context_caching.dto.CacheInfo
import io.github.cmsong111.context_caching.dto.CacheTtlRequest
import io.github.cmsong111.context_caching.dto.CachedQuestionRequest
import io.github.cmsong111.context_caching.dto.InlineQuestionRequest
import io.github.cmsong111.context_caching.service.ContextCachingService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile

/**
 * Gemini Context Caching API
 *
 * 캐시 이름은 `cachedContents/abc123` 형태이므로, 경로 변수에는 `cachedContents/` 뒤의 ID만 전달합니다.
 */
@RestController
@RequestMapping("/api/caches")
class ContextCachingController(
    private val contextCachingService: ContextCachingService
) {

    /**
     * 대용량 텍스트로 캐시 생성
     * 예시: POST /api/caches { "displayName": "spring-docs", "content": "...", "ttlMinutes": 30 }
     */
    @PostMapping
    fun createCache(@RequestBody request: CacheCreateRequest): ResponseEntity<CacheInfo> {
        return ResponseEntity.ok(contextCachingService.createCache(request))
    }

    /**
     * 텍스트 파일 업로드로 캐시 생성
     * 예시: curl -F "file=@manual.txt" -F "ttlMinutes=30" http://localhost:8095/api/caches/upload
     */
    @PostMapping("/upload")
    fun uploadCache(
        @RequestParam file: MultipartFile,
        @RequestParam(required = false) systemInstruction: String?,
        @RequestParam(defaultValue = "60") ttlMinutes: Long
    ): ResponseEntity<CacheInfo> {
        val request = CacheCreateRequest(
            displayName = file.originalFilename ?: "uploaded-document",
            content = String(file.bytes, Charsets.UTF_8),
            systemInstruction = systemInstruction,
            ttlMinutes = ttlMinutes
        )
        return ResponseEntity.ok(contextCachingService.createCache(request))
    }

    @GetMapping
    fun listCaches(): List<CacheInfo> = contextCachingService.listCaches()

    @GetMapping("/{cacheId}")
    fun getCache(@PathVariable cacheId: String): ResponseEntity<CacheInfo> {
        return contextCachingService.getCache(toName(cacheId))
            ?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.notFound().build()
    }

    /**
     * 캐시 기반 질의
     * 예시: POST /api/caches/abc123/ask { "question": "3장의 핵심 내용을 요약해줘" }
     */
    @PostMapping("/{cacheId}/ask")
    fun askWithCache(
        @PathVariable cacheId: String,
        @RequestBody request: CachedQuestionRequest
    ): AnswerResponse {
        return contextCachingService.askWithCache(toName(cacheId), request.question)
    }

    /**
     * 비교용: 캐시 없이 문서 전체를 매번 전송하는 질의
     */
    @PostMapping("/inline/ask")
    fun askWithoutCache(@RequestBody request: InlineQuestionRequest): AnswerResponse {
        return contextCachingService.askWithoutCache(request.content, request.question)
    }

    /**
     * 캐시 TTL 연장
     */
    @PatchMapping("/{cacheId}/ttl")
    fun updateTtl(
        @PathVariable cacheId: String,
        @RequestBody request: CacheTtlRequest
    ): ResponseEntity<CacheInfo> {
        return contextCachingService.updateTtl(toName(cacheId), request.ttlMinutes)
            ?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.notFound().build()
    }

    /**
     * 문서 변경 시 캐시 재생성 (기존 캐시 삭제 → 새 캐시 생성)
     */
    @PutMapping("/{cacheId}")
    fun refreshCache(
        @PathVariable cacheId: String,
        @RequestBody request: CacheCreateRequest
    ): CacheInfo {
        return contextCachingService.refreshCache(toName(cacheId), request)
    }

    /**
     * 캐시 무효화(삭제)
     */
    @DeleteMapping("/{cacheId}")
    fun deleteCache(@PathVariable cacheId: String): ResponseEntity<Void> {
        return if (contextCachingService.deleteCache(toName(cacheId))) {
            ResponseEntity.noContent().build()
        } else {
            ResponseEntity.notFound().build()
        }
    }

    private fun toName(cacheId: String): String =
        if (cacheId.startsWith("cachedContents/")) cacheId else "cachedContents/$cacheId"
}
