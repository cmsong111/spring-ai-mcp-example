package io.github.cmsong111.tool_search.dto

import io.github.cmsong111.tool_search.advisor.IterationTrace

/**
 * 정적 등록 vs 동적 검색 비교 결과
 *
 * @property mode static(전체 도구 정적 등록) 또는 dynamic(도구 검색 기반 동적 주입)
 * @property registeredToolCount 애플리케이션에 등록된 전체 도구 수
 * @property iterations 도구 호출 루프의 반복별로 모델에게 전달된 도구 목록과 토큰 사용량
 * @property totalPromptTokens 전체 반복의 입력 토큰 합계 (ToolCallingAdvisor가 누적한 값)
 */
data class ToolSearchResult(
    val mode: String,
    val answer: String,
    val registeredToolCount: Int,
    val iterations: List<IterationTrace>,
    val totalPromptTokens: Int,
    val totalCompletionTokens: Int,
    val totalTokens: Int
)

data class ComparisonResult(
    val question: String,
    val static: ToolSearchResult,
    val dynamic: ToolSearchResult
)
