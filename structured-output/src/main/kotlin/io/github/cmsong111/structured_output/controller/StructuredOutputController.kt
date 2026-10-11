package io.github.cmsong111.structured_output.controller

import io.github.cmsong111.structured_output.dto.BookRecommendation
import io.github.cmsong111.structured_output.dto.CuratedBook
import io.github.cmsong111.structured_output.dto.OutputSchemaResponse
import io.github.cmsong111.structured_output.dto.ReadingCuration
import io.github.cmsong111.structured_output.service.StructuredOutputService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/structured")
class StructuredOutputController(
    private val structuredOutputService: StructuredOutputService
) {

    /**
     * BeanOutputConverter가 생성한 포맷 지시문과 JSON Schema 조회
     * 예시: GET /api/structured/schema
     */
    @GetMapping("/schema")
    fun schema(): OutputSchemaResponse = structuredOutputService.describeSchema()

    /**
     * 평면 DTO 매핑
     * 예시: GET /api/structured/book?topic=스프링부트
     */
    @GetMapping("/book")
    fun book(@RequestParam topic: String): ResponseEntity<BookRecommendation> {
        return structuredOutputService.recommendBook(topic)
            ?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.noContent().build()
    }

    /**
     * 중첩 객체 + Enum 매핑 (프롬프트 기반)
     * 예시: GET /api/structured/curation?theme=객체지향 설계
     */
    @GetMapping("/curation")
    fun curation(@RequestParam theme: String): ResponseEntity<ReadingCuration> {
        return structuredOutputService.curate(theme)
            ?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.noContent().build()
    }

    /**
     * 중첩 객체 + Enum 매핑 (Provider-Native JSON Schema)
     * 예시: GET /api/structured/curation/native?theme=객체지향 설계
     */
    @GetMapping("/curation/native")
    fun curationNative(@RequestParam theme: String): ResponseEntity<ReadingCuration> {
        return structuredOutputService.curateNative(theme)
            ?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.noContent().build()
    }

    /**
     * Gemini responseMimeType / responseSchema 옵션 직접 지정
     * 예시: GET /api/structured/curation/gemini-options?theme=객체지향 설계
     */
    @GetMapping("/curation/gemini-options")
    fun curationWithGeminiOptions(@RequestParam theme: String): ResponseEntity<ReadingCuration> {
        return structuredOutputService.curateWithGeminiOptions(theme)
            ?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.noContent().build()
    }

    /**
     * 제네릭 리스트 매핑 (ParameterizedTypeReference)
     * 예시: GET /api/structured/books?topic=데이터베이스&count=3
     */
    @GetMapping("/books")
    fun books(
        @RequestParam topic: String,
        @RequestParam(defaultValue = "3") count: Int
    ): List<CuratedBook> = structuredOutputService.recommendBooks(topic, count)
}
