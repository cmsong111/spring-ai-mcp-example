package io.github.cmsong111.observability_evaluation

import io.github.cmsong111.observability_evaluation.service.EvaluationService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
class ObservabilityEvaluationApplicationTests {

    @Autowired
    private lateinit var evaluationService: EvaluationService

    @Test
    fun contextLoads() {
        assertThat(evaluationService).isNotNull
    }
}
