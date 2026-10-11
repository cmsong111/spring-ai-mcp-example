package io.github.cmsong111.safety_settings

import org.springframework.ai.chat.client.ChatClient
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
class SafetySettingsApplication {

    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem("당신은 사내 고객센터 AI 어시스턴트입니다. 정중하고 간결하게 답변하세요.")
            .build()
    }
}

fun main(args: Array<String>) {
    runApplication<SafetySettingsApplication>(*args)
}
