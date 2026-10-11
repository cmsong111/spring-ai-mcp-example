package io.github.cmsong111.search_grounding.dto

/**
 * Google Search Grounding 결과
 *
 * @property answer 모델의 최종 답변 (strict 모드에서 출처가 없으면 안내 문구로 대체)
 * @property grounded 출처(웹 검색 결과)가 하나 이상 연결되었는지 여부
 * @property webSearchQueries Gemini가 내부적으로 실행한 Google 검색 쿼리
 * @property sources 답변의 근거가 된 웹 문서 목록
 * @property citations 답변 문장(segment)과 근거 출처 인덱스의 매핑
 * @property searchEntryPointHtml Google 검색 추천(Search Suggestions) 칩 HTML. Google 정책상 Grounding 결과를 노출할 때 함께 표시해야 합니다.
 */
data class GroundedAnswer(
    val answer: String,
    val grounded: Boolean,
    val webSearchQueries: List<String>,
    val sources: List<GroundingSource>,
    val citations: List<Citation>,
    val searchEntryPointHtml: String?
)

data class GroundingSource(
    val index: Int,
    val title: String?,
    val uri: String?,
    val domain: String?
)

data class Citation(
    val text: String,
    val sourceIndices: List<Int>,
    val confidenceScores: List<Float>
)
