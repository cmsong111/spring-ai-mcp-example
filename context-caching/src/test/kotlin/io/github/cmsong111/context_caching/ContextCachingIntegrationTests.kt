package io.github.cmsong111.context_caching

import io.github.cmsong111.context_caching.dto.CacheCreateRequest
import io.github.cmsong111.context_caching.service.ContextCachingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

/**
 * 실제 Gemini API를 호출하는 통합 테스트
 * - 캐시 최소 토큰 수(모델별 상이)를 넘기기 위해 반복 문서를 생성합니다.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class ContextCachingIntegrationTests {

    @Autowired
    private lateinit var contextCachingService: ContextCachingService

    @Test
    fun `캐시 생성 후 질의 시 캐시 토큰이 사용되고 삭제된다`() {
        val document = buildString {
            repeat(400) { i ->
                appendLine("제${i + 1}조 (사내 규정) 직원은 업무 시간 중 보안 수칙을 준수하여야 하며, 위반 시 인사위원회에 회부될 수 있다. 관리 코드는 RULE-${1000 + i}이다.")
            }
        }

        val cache = contextCachingService.createCache(
            CacheCreateRequest(
                displayName = "integration-test-rules",
                content = document,
                systemInstruction = "당신은 사내 규정 안내 담당자입니다. 문서에 근거해 간결하게 답변하세요.",
                ttlMinutes = 5
            )
        )
        println("=== [ContextCaching] Created: $cache ===")

        try {
            val answer = contextCachingService.askWithCache(cache.name!!, "제7조의 관리 코드는 무엇인가요?")
            println("=== [ContextCaching] Answer: ${answer.answer}")
            println("=== [ContextCaching] Usage: ${answer.usage}")

            assertThat(answer.answer).contains("RULE-1006")
            assertThat(answer.usage.cachedContentTokenCount).isNotNull().isGreaterThan(0)
        } finally {
            assertThat(contextCachingService.deleteCache(cache.name!!)).isTrue()
        }
    }
}
