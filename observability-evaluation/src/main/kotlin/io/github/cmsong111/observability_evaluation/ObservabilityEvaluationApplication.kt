package io.github.cmsong111.observability_evaluation

import org.springframework.ai.chat.client.ChatClient
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
class ObservabilityEvaluationApplication {

    /**
     * 답변 생성용 ChatClient
     * - ChatClient / ChatModel 호출은 Micrometer Observation으로 자동 계측됩니다.
     *   (gen_ai.client.operation, gen_ai.client.token.usage, spring.ai.chat.client)
     */
    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem("당신은 사내 규정 안내 담당자입니다. 반드시 제공된 문맥(Context)에 근거해서만 한국어로 간결하게 답변하세요.")
            .build()
    }
}

fun main(args: Array<String>) {
    runApplication<ObservabilityEvaluationApplication>(*args)
}
