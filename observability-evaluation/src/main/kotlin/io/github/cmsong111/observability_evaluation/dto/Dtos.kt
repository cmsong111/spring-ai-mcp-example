package io.github.cmsong111.observability_evaluation.dto

/**
 * 질문 요청
 */
data class QuestionRequest(
    val question: String
)

/**
 * 사실 검증 요청
 *
 * @property claim 검증할 주장(문장). 예: "미사용 연차는 10일까지 이월할 수 있다."
 */
data class FactCheckRequest(
    val claim: String
)

/**
 * RAG 답변 (참고 문서 ID 포함)
 */
data class RagAnswer(
    val question: String,
    val answer: String,
    val sourceDocumentIds: List<String>
)

/**
 * 평가 결과
 *
 * @property evaluator 사용한 평가기 이름 (relevancy / fact-checking)
 * @property pass 평가 통과 여부
 * @property score 점수 (Spring AI 기본 평가기는 통과 1.0 / 실패 0.0)
 */
data class EvaluationResult(
    val evaluator: String,
    val target: String,
    val answer: String?,
    val pass: Boolean,
    val score: Float,
    val sourceDocumentIds: List<String>
)
