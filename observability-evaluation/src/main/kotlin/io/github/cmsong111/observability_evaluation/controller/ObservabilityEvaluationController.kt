package io.github.cmsong111.observability_evaluation.controller

import io.github.cmsong111.observability_evaluation.dto.EvaluationResult
import io.github.cmsong111.observability_evaluation.dto.FactCheckRequest
import io.github.cmsong111.observability_evaluation.dto.QuestionRequest
import io.github.cmsong111.observability_evaluation.dto.RagAnswer
import io.github.cmsong111.observability_evaluation.service.AssistantService
import io.github.cmsong111.observability_evaluation.service.EvaluationService
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class ObservabilityEvaluationController(
    private val assistantService: AssistantService,
    private val evaluationService: EvaluationService
) {

    /**
     * RAG 질의응답 (메트릭/트레이스 생성용)
     * 예시: POST /api/ask { "question": "연차는 며칠까지 이월할 수 있나요?" }
     */
    @PostMapping("/ask")
    fun ask(@RequestBody request: QuestionRequest): RagAnswer {
        return assistantService.ask(request.question).first
    }

    /**
     * 답변 생성 + RelevancyEvaluator 평가
     * 예시: POST /api/evaluate/relevancy { "question": "재택근무는 주 몇 회까지 가능한가요?" }
     */
    @PostMapping("/evaluate/relevancy")
    fun evaluateRelevancy(@RequestBody request: QuestionRequest): EvaluationResult {
        return evaluationService.evaluateRelevancy(request.question)
    }

    /**
     * FactCheckingEvaluator 사실 검증
     * 예시: POST /api/evaluate/fact-check { "claim": "미사용 연차는 10일까지 이월할 수 있다." }
     */
    @PostMapping("/evaluate/fact-check")
    fun factCheck(@RequestBody request: FactCheckRequest): EvaluationResult {
        return evaluationService.factCheck(request.claim)
    }
}
