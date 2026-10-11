package io.github.cmsong111.context_caching.dto

import org.springframework.ai.google.genai.cache.GoogleGenAiCachedContent
import java.time.Instant

/**
 * 캐시 생성 요청
 *
 * @property displayName 콘솔/목록에서 식별하기 위한 이름
 * @property content 캐시할 대용량 문서 본문 (모델별 최소 토큰 수 이상이어야 합니다)
 * @property systemInstruction 캐시 안에 함께 저장할 시스템 프롬프트
 * @property ttlMinutes 캐시 수명(분). 만료되면 서버에서 자동 삭제됩니다.
 */
data class CacheCreateRequest(
    val displayName: String,
    val content: String,
    val systemInstruction: String? = null,
    val ttlMinutes: Long = 60
)

/**
 * 캐시 TTL 연장 요청
 */
data class CacheTtlRequest(
    val ttlMinutes: Long
)

/**
 * 캐시 질의 요청
 */
data class CachedQuestionRequest(
    val question: String
)

/**
 * 캐시 없이 문서를 매번 전송하는 비교용 질의 요청
 */
data class InlineQuestionRequest(
    val content: String,
    val question: String
)

/**
 * 캐시 메타데이터 응답
 */
data class CacheInfo(
    val name: String?,
    val displayName: String?,
    val model: String?,
    val createTime: Instant?,
    val expireTime: Instant?,
    val remainingTtlSeconds: Long?,
    val totalTokenCount: Int?
) {
    companion object {
        fun from(cachedContent: GoogleGenAiCachedContent): CacheInfo {
            return CacheInfo(
                name = cachedContent.name,
                displayName = cachedContent.displayName,
                model = cachedContent.model,
                createTime = cachedContent.createTime,
                expireTime = cachedContent.expireTime,
                remainingTtlSeconds = cachedContent.remainingTtl?.seconds,
                totalTokenCount = cachedContent.usageMetadata?.totalTokenCount()?.orElse(null)
            )
        }
    }
}

/**
 * 토큰 사용량 (캐시 히트 토큰 수 포함)
 *
 * @property cachedContentTokenCount 캐시에서 재사용된 입력 토큰 수 (할인 단가 적용 대상)
 */
data class TokenUsage(
    val promptTokens: Int?,
    val completionTokens: Int?,
    val totalTokens: Int?,
    val cachedContentTokenCount: Int?
)

/**
 * 질의 응답
 */
data class AnswerResponse(
    val answer: String,
    val usage: TokenUsage,
    val elapsedMillis: Long
)
