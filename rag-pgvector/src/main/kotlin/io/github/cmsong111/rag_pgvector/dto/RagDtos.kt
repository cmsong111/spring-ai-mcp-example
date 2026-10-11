package io.github.cmsong111.rag_pgvector.dto

/** 벡터 스토어에 적재할 문서 */
data class DocumentRequest(
    val text: String,
    val metadata: Map<String, Any> = emptyMap(),
)

/**
 * 유사도 검색 / 질의응답 공통 검색 조건
 *
 * @property topK 검색할 최대 청크 수
 * @property similarityThreshold 0.0 ~ 1.0, 이 값보다 유사도가 낮은 청크는 제외
 * @property filterExpression 메타데이터 필터 (예: "department == 'HR' && year >= 2025")
 */
data class AskRequest(
    val question: String,
    val topK: Int = 3,
    val similarityThreshold: Double = 0.5,
    val filterExpression: String? = null,
)

data class SearchResult(
    val id: String,
    val score: Double?,
    val text: String,
    val metadata: Map<String, Any>,
)

data class AskResponse(
    val answer: String,
    val sources: List<SearchResult>,
)
