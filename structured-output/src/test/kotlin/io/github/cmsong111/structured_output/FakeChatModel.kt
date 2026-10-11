package io.github.cmsong111.structured_output

import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.ChatOptions
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions

/**
 * 고정된 응답을 돌려주고, 전달받은 Prompt를 기록하는 테스트용 ChatModel
 * 실제 Gemini를 호출하지 않고 ChatClient가 만든 최종 요청(프롬프트/옵션)을 검증할 수 있습니다.
 */
class FakeChatModel(private val responseText: String) : ChatModel {

    val prompts = mutableListOf<Prompt>()

    override fun call(prompt: Prompt): ChatResponse {
        prompts += prompt
        return ChatResponse(listOf(Generation(AssistantMessage(responseText))))
    }

    override fun getOptions(): ChatOptions = GoogleGenAiChatOptions.builder()
        .model("gemini-3.5-flash-lite")
        .build()
}
