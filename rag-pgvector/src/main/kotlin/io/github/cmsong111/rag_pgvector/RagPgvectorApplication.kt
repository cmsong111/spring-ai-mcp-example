package io.github.cmsong111.rag_pgvector

import org.springframework.ai.chat.client.ChatClient
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
class RagPgvectorApplication {

    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem("당신은 사내 규정 문서를 근거로만 답변하는 사내 지식 도우미입니다. 한국어로 간결하게 답변하세요.")
            .build()
    }
}

fun main(args: Array<String>) {
    runApplication<RagPgvectorApplication>(*args)
}
