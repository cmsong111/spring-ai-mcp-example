package io.github.cmsong111.generate_text

import io.github.cmsong111.generate_text.config.ModelProperties
import io.github.cmsong111.generate_text.dto.ModelTier
import io.github.cmsong111.generate_text.service.TextGenerationService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.MessageType
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.ai.google.genai.common.GoogleGenAiThinkingLevel

/**
 * API 키 없이 실행되는 단위 테스트
 *
 * ChatModel만 Mockito로 대체하고 실제 ChatClient를 구성하여,
 * 서비스가 만든 Prompt(시스템/유저 메시지, 옵션)가 모델에 올바르게 전달되는지 검증합니다.
 */
class TextGenerationServiceTests {

    private lateinit var chatModel: ChatModel
    private lateinit var service: TextGenerationService

    @BeforeEach
    fun setUp() {
        chatModel = mock(ChatModel::class.java)
        `when`(chatModel.options).thenReturn(GoogleGenAiChatOptions.builder().build())
        `when`(chatModel.call(any(Prompt::class.java)))
            .thenReturn(ChatResponse(listOf(Generation(AssistantMessage("모의 응답입니다.")))))

        val chatClient = ChatClient.builder(chatModel)
            .defaultSystem("당신은 친절하고 전문적인 AI 어시스턴트입니다.")
            .defaultOptions(GoogleGenAiChatOptions.builder().temperature(0.7))
            .build()

        service = TextGenerationService(chatClient, ModelProperties(fast = "fast-model", reasoning = "reasoning-model"))
    }

    @Test
    fun `단순 텍스트 생성 시 시스템 프롬프트와 유저 메시지가 함께 전달된다`() {
        val result = service.generateSimple("Spring AI란?")

        assertThat(result).isEqualTo("모의 응답입니다.")

        val prompt = capturePrompt()
        assertThat(prompt.instructions.map { it.messageType })
            .containsExactly(MessageType.SYSTEM, MessageType.USER)
        assertThat(prompt.userMessage.text).isEqualTo("Spring AI란?")
        assertThat(prompt.options?.temperature).isEqualTo(0.7)
    }

    @Test
    fun `요청 시스템 프롬프트가 기본 시스템 프롬프트를 대체한다`() {
        service.generateWithSystem("5세 아이에게 설명하듯 말해줘", "양자역학이 뭐야?")

        val prompt = capturePrompt()
        assertThat(prompt.systemMessage.text).isEqualTo("5세 아이에게 설명하듯 말해줘")
    }

    @Test
    fun `FAST 등급은 경량 모델로 호출된다`() {
        val response = service.generateWithModel(ModelTier.FAST, "안녕")

        val options = capturePrompt().options as GoogleGenAiChatOptions
        assertThat(options.model).isEqualTo("fast-model")
        assertThat(options.temperature).isEqualTo(0.7) // defaultOptions와 병합
        assertThat(response.model).isEqualTo("fast-model")
        assertThat(response.result).isEqualTo("모의 응답입니다.")
    }

    @Test
    fun `REASONING 등급은 추론 모델과 Thinking Level HIGH로 호출된다`() {
        service.generateWithModel(ModelTier.REASONING, "1부터 100까지 소수의 합은?")

        val options = capturePrompt().options as GoogleGenAiChatOptions
        assertThat(options.model).isEqualTo("reasoning-model")
        assertThat(options.thinkingLevel).isEqualTo(GoogleGenAiThinkingLevel.HIGH)
    }

    private fun capturePrompt(): Prompt {
        val captor = ArgumentCaptor.forClass(Prompt::class.java)
        verify(chatModel).call(captor.capture())
        return captor.value
    }
}
