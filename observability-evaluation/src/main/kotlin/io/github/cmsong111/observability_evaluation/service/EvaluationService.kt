package io.github.cmsong111.observability_evaluation.service

import io.github.cmsong111.observability_evaluation.dto.EvaluationResult
import io.github.cmsong111.observability_evaluation.knowledge.KnowledgeBase
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator
import org.springframework.ai.chat.evaluation.RelevancyEvaluator
import org.springframework.ai.evaluation.EvaluationRequest
import org.springframework.stereotype.Service

/**
 * LLM-as-a-Judge 기반 응답 품질 평가
 *
 * - RelevancyEvaluator: 질문 / 답변 / 검색 문맥을 심사 모델에게 주고 "답변이 문맥에 부합하는가"를 YES/NO로 판정
 * - FactCheckingEvaluator: 주장(claim)이 문서(document)로 뒷받침되는가를 yes/no로 판정
 *
 * 평가 결과는 `ai.evaluation.result` 카운터로 기록되어 Prometheus/Grafana에서 통과율을 추적할 수 있습니다.
 */
@Service
class EvaluationService(
    private val assistantService: AssistantService,
    private val knowledgeBase: KnowledgeBase,
    judgeChatClientBuilder: ChatClient.Builder,
    private val meterRegistry: MeterRegistry
) {

    // 심사(Judge)용 ChatClient.Builder — 답변 생성용 ChatClient의 시스템 프롬프트가 섞이지 않도록 별도 빌더 사용
    private val relevancyEvaluator = RelevancyEvaluator.builder()
        .chatClientBuilder(judgeChatClientBuilder)
        .build()

    private val factCheckingEvaluator = FactCheckingEvaluator.builder(judgeChatClientBuilder)
        .build()

    /**
     * 질문에 대해 RAG 답변을 생성한 뒤, 답변이 검색 문맥에 부합하는지 평가합니다.
     */
    fun evaluateRelevancy(question: String): EvaluationResult {
        val (ragAnswer, documents) = assistantService.ask(question)

        val response = relevancyEvaluator.evaluate(
            EvaluationRequest(question, documents, ragAnswer.answer)
        )
        record("relevancy", response.isPass)

        return EvaluationResult(
            evaluator = "relevancy",
            target = question,
            answer = ragAnswer.answer,
            pass = response.isPass,
            score = response.score,
            sourceDocumentIds = ragAnswer.sourceDocumentIds
        )
    }

    /**
     * 주장(claim)이 지식 베이스 문서로 뒷받침되는지 평가합니다.
     */
    fun factCheck(claim: String): EvaluationResult {
        val documents = knowledgeBase.search(claim).ifEmpty { knowledgeBase.all() }

        val response = factCheckingEvaluator.evaluate(
            EvaluationRequest(documents, claim)
        )
        record("fact-checking", response.isPass)

        return EvaluationResult(
            evaluator = "fact-checking",
            target = claim,
            answer = null,
            pass = response.isPass,
            score = response.score,
            sourceDocumentIds = documents.map { it.id }
        )
    }

    private fun record(evaluator: String, pass: Boolean) {
        meterRegistry.counter("ai.evaluation.result", "evaluator", evaluator, "pass", pass.toString())
            .increment()
    }
}
