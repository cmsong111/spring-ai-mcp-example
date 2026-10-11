package io.github.cmsong111.generate_text

import io.github.cmsong111.generate_text.config.ModelProperties
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
@EnableConfigurationProperties(ModelProperties::class)
class GenerateTextApplication {

    /**
     * ChatClient 빈 구성
     *
     * - defaultSystem: 모든 요청에 공통으로 적용되는 시스템 프롬프트(페르소나)
     * - defaultOptions: 모든 요청에 공통으로 적용되는 모델 파라미터 (application.yaml 값보다 우선합니다)
     */
    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem("당신은 친절하고 전문적인 AI 어시스턴트입니다.")
            .defaultOptions(
                GoogleGenAiChatOptions.builder()
                    .temperature(0.7)
                    .maxOutputTokens(2048)
            )
            .build()
    }
}

fun main(args: Array<String>) {
    runApplication<GenerateTextApplication>(*args)
}
