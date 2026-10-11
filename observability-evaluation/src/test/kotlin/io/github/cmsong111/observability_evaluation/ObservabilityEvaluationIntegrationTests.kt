package io.github.cmsong111.observability_evaluation

import io.github.cmsong111.observability_evaluation.service.AssistantService
import io.github.cmsong111.observability_evaluation.service.EvaluationService
import io.micrometer.core.instrument.MeterRegistry
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

/**
 * 실제 Gemini API를 호출하는 품질 회귀(Regression) 테스트
 * - CI에서 API 키를 시크릿으로 주입해 실행하면, 프롬프트/모델 변경으로 인한 답변 품질 저하를 조기에 감지할 수 있습니다.
 */
@SpringBootTest
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class ObservabilityEvaluationIntegrationTests {

    @Autowired
    private lateinit var assistantService: AssistantService

    @Autowired
    private lateinit var evaluationService: EvaluationService

    @Autowired
    private lateinit var meterRegistry: MeterRegistry

    @Test
    fun `모델 호출 시 gen_ai 토큰 사용량 메트릭이 기록된다`() {
        val (answer, _) = assistantService.ask("재택근무는 주 몇 회까지 신청할 수 있나요?")
        println("=== [Observability] Answer: ${answer.answer}")

        val tokenCounters = meterRegistry.find("gen_ai.client.token.usage").counters()
        tokenCounters.forEach { println("${it.id.tags} -> ${it.count()}") }

        assertThat(tokenCounters).isNotEmpty
        assertThat(tokenCounters.sumOf { it.count() }).isGreaterThan(0.0)
        assertThat(meterRegistry.find("gen_ai.client.operation").timers()).isNotEmpty
    }

    @Test
    fun `문맥에 근거한 답변은 RelevancyEvaluator를 통과한다`() {
        val result = evaluationService.evaluateRelevancy("미사용 연차는 며칠까지 다음 해로 이월할 수 있나요?")
        println("=== [Evaluation] $result")

        assertThat(result.pass).isTrue()
    }

    @Test
    fun `문서와 일치하는 주장은 통과하고 틀린 주장은 실패한다`() {
        val supported = evaluationService.factCheck("야근 시 1인당 식대 한도는 15,000원이다.")
        val unsupported = evaluationService.factCheck("직무 관련 외부 교육비는 연간 500만 원까지 지원한다.")
        println("=== [FactCheck] supported=$supported")
        println("=== [FactCheck] unsupported=$unsupported")

        assertThat(supported.pass).isTrue()
        assertThat(unsupported.pass).isFalse()
    }
}
