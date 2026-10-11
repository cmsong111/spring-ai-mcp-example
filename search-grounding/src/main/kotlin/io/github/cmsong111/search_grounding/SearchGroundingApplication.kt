package io.github.cmsong111.search_grounding

import org.springframework.ai.chat.client.ChatClient
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
class SearchGroundingApplication {

    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem("당신은 최신 정보를 정확하게 전달하는 AI 어시스턴트입니다. 가능한 한 검색 결과를 근거로 답변하세요.")
            .build()
    }
}

fun main(args: Array<String>) {
    runApplication<SearchGroundingApplication>(*args)
}
