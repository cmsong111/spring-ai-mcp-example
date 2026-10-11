package io.github.cmsong111.generate_text.controller

import io.github.cmsong111.generate_text.dto.BookRecommendation
import io.github.cmsong111.generate_text.dto.GenerationRequest
import io.github.cmsong111.generate_text.dto.ModelGenerationResponse
import io.github.cmsong111.generate_text.dto.ModelTier
import io.github.cmsong111.generate_text.service.TextGenerationService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/generate")
class TextGenerationController(
    private val textGenerationService: TextGenerationService
) {

    /**
     * 간단한 텍스트 생성 GET API
     * 예시: GET /api/generate?prompt=인공지능이란 무엇인가요?
     */
    @GetMapping
    fun generateSimple(@RequestParam prompt: String): ResponseEntity<Map<String, String>> {
        val result = textGenerationService.generateSimple(prompt)
        return ResponseEntity.ok(mapOf("result" to result))
    }

    /**
     * 시스템 프롬프트(페르소나)가 포함된 텍스트 생성 POST API
     * 예시: POST /api/generate/custom { "systemPrompt": "5세 아이에게 설명하듯 말해줘", "prompt": "양자역학이 뭐야?" }
     */
    @PostMapping("/custom")
    fun generateCustom(@RequestBody request: GenerationRequest): ResponseEntity<Map<String, String>> {
        val result = if (request.systemPrompt != null) {
            textGenerationService.generateWithSystem(request.systemPrompt, request.prompt)
        } else {
            textGenerationService.generateSimple(request.prompt)
        }
        return ResponseEntity.ok(mapOf("result" to result))
    }

    /**
     * 요청 단위 모델 스위칭 API
     * 예시: GET /api/generate/model?tier=REASONING&prompt=1부터 100까지 소수의 합은?
     */
    @GetMapping("/model")
    fun generateWithModel(
        @RequestParam(defaultValue = "FAST") tier: ModelTier,
        @RequestParam prompt: String
    ): ResponseEntity<ModelGenerationResponse> {
        return ResponseEntity.ok(textGenerationService.generateWithModel(tier, prompt))
    }

    /**
     * 구조화된 데이터(도서 추천 DTO) 반환 API
     * 예시: GET /api/generate/book?topic=스프링부트
     */
    @GetMapping("/book")
    fun recommendBook(@RequestParam topic: String): ResponseEntity<BookRecommendation> {
        val recommendation = textGenerationService.recommendBook(topic)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(recommendation)
    }
}
