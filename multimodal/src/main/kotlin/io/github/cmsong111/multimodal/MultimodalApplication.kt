package io.github.cmsong111.multimodal

import org.springframework.ai.chat.client.ChatClient
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
class MultimodalApplication {

    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem("당신은 이미지와 음성 자료를 정확하게 분석하는 AI 어시스턴트입니다. 자료에 없는 내용은 추측하지 마세요.")
            .build()
    }
}

fun main(args: Array<String>) {
    runApplication<MultimodalApplication>(*args)
}
