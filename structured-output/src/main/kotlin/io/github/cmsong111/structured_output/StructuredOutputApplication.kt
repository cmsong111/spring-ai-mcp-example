package io.github.cmsong111.structured_output

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
class StructuredOutputApplication {

    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem("당신은 개발자를 위한 전문 북 큐레이터입니다. 실제로 출간된 도서만 추천하세요.")
            .defaultAdvisors(SimpleLoggerAdvisor())
            .build()
    }
}

fun main(args: Array<String>) {
    runApplication<StructuredOutputApplication>(*args)
}
