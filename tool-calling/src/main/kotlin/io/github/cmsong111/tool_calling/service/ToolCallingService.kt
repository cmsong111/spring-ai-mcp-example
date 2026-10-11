package io.github.cmsong111.tool_calling.service

import io.github.cmsong111.tool_calling.tools.OrderTools
import io.github.cmsong111.tool_calling.tools.WeatherTools
import org.springframework.ai.chat.client.ChatClient
import org.springframework.stereotype.Service

@Service
class ToolCallingService(
    private val chatClient: ChatClient,
    private val orderTools: OrderTools,
    private val weatherTools: WeatherTools
) {

    /**
     * 도구(Function Calling)를 바인딩한 대화
     *
     * 1. Gemini가 질문을 분석해 필요한 도구 호출(Function Call)을 요청
     * 2. Spring AI(ToolCallingAdvisor)가 해당 `@Tool` 메서드를 실행
     * 3. 실행 결과를 다시 Gemini에게 전달
     * 4. Gemini가 결과를 바탕으로 최종 자연어 답변을 생성
     */
    fun chat(message: String): String {
        return chatClient.prompt()
            .user(message)
            .tools(orderTools, weatherTools)
            .call()
            .content() ?: ""
    }

    /**
     * 비교용: 도구 없이 호출 (실시간 데이터에 접근할 수 없어 답변하지 못하는 것을 확인)
     */
    fun chatWithoutTools(message: String): String {
        return chatClient.prompt()
            .user(message)
            .call()
            .content() ?: ""
    }
}
