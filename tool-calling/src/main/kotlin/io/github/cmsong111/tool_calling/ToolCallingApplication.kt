package io.github.cmsong111.tool_calling

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor
import org.springframework.ai.util.json.JsonParser
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
class ToolCallingApplication {

    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem(
                """
                당신은 온라인 쇼핑몰의 고객 지원 AI 어시스턴트입니다.
                주문, 배송, 날씨, 현재 시각 등 실시간 정보가 필요한 질문은 반드시 제공된 도구를 호출해 확인한 뒤 답변하세요.
                도구가 오류를 반환하면 그 내용을 사용자에게 정중하게 설명하고, 추측으로 정보를 만들어내지 마세요.
                """.trimIndent()
            )
            .build()
    }

    /**
     * 도구 실행 예외를 JSON 형태의 도구 결과로 변환
     *
     * 기본 DefaultToolExecutionExceptionProcessor는 예외 메시지를 일반 문자열 그대로 반환합니다.
     * 그런데 Spring AI 2.0.1의 GoogleGenAiChatModel은 도구 결과를 Gemini FunctionResponse(Map)로 만들기 위해
     * JSON으로 파싱하므로, 일반 문자열이면 `Failed to parse JSON` 예외로 요청 전체가 실패합니다.
     * 그래서 `{"error": "..."}` 형태의 JSON으로 감싸서 모델에게 돌려줍니다.
     */
    @Bean
    fun toolExecutionExceptionProcessor(): ToolExecutionExceptionProcessor {
        return ToolExecutionExceptionProcessor { exception ->
            JsonParser.toJson(mapOf("error" to exception.message))
        }
    }
}

fun main(args: Array<String>) {
    runApplication<ToolCallingApplication>(*args)
}
