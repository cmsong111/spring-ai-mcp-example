package io.github.cmsong111.search_grounding.dto

/**
 * ChatClient(Spring AI 추상화)로 Grounding을 호출한 결과
 *
 * @property answer 모델의 최종 답변
 * @property serverSideToolInvocations includeServerSideToolInvocations=true일 때 AssistantMessage 메타데이터로 노출되는 서버 측 도구(Google Search) 호출 내역
 */
data class SpringAiGroundedAnswer(
    val answer: String,
    val serverSideToolInvocations: List<Map<String, Any?>>
)
