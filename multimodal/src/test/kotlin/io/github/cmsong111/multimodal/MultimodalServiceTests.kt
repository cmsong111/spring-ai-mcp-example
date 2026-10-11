package io.github.cmsong111.multimodal

import io.github.cmsong111.multimodal.service.MultimodalService
import io.github.cmsong111.multimodal.support.MediaFile
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.util.MimeType

/**
 * 실제 Gemini 대신 고정 응답을 돌려주는 [FakeChatModel]로 ChatClient를 구성하여,
 * Media가 UserMessage에 올바르게 실리는지와 DTO 변환을 검증합니다.
 */
class MultimodalServiceTests {

    @Test
    fun `영수증 이미지를 Media로 전달하고 응답을 Receipt로 변환한다`() {
        val chatModel = FakeChatModel(
            """
            {"storeName":"스프링 카페","purchasedAt":"2026-10-11T09:30:00",
             "items":[{"name":"아메리카노","quantity":2,"unitPrice":4500,"amount":9000}],
             "totalAmount":9000,"currency":"KRW"}
            """.trimIndent()
        )
        val service = MultimodalService(ChatClient.builder(chatModel).build())
        val image = MediaFile("receipt.png", MimeType.valueOf("image/png"), byteArrayOf(1, 2, 3))

        val receipt = service.analyzeReceipt(image)

        assertThat(receipt.storeName).isEqualTo("스프링 카페")
        assertThat(receipt.items).hasSize(1)
        assertThat(receipt.totalAmount).isEqualTo(9000)

        val media = chatModel.lastPrompt!!.userMessage.media.single()
        assertThat(media.mimeType.toString()).isEqualTo("image/png")
        assertThat(media.dataAsByteArray).isEqualTo(byteArrayOf(1, 2, 3))
    }

    @Test
    fun `회의 녹음을 Media로 전달하고 응답을 MeetingMinutes로 변환한다`() {
        val chatModel = FakeChatModel(
            """
            {"title":"주간 회의","summary":"금요일 배포를 확정했습니다.","participants":["남주","지수"],
             "decisions":["금요일 배포"],
             "actionItems":[{"owner":"남주","task":"예제 모듈 정리","dueDate":"수요일까지"}]}
            """.trimIndent()
        )
        val service = MultimodalService(ChatClient.builder(chatModel).build())
        val audio = MediaFile("meeting.mp3", MimeType.valueOf("audio/mp3"), byteArrayOf(4, 5, 6))

        val minutes = service.summarizeMeeting(audio)

        assertThat(minutes.actionItems.single().owner).isEqualTo("남주")
        assertThat(chatModel.lastPrompt!!.userMessage.media.single().mimeType.toString()).isEqualTo("audio/mp3")
    }

    private class FakeChatModel(private val reply: String) : ChatModel {
        var lastPrompt: Prompt? = null

        override fun call(prompt: Prompt): ChatResponse {
            lastPrompt = prompt
            return ChatResponse(listOf(Generation(AssistantMessage(reply))))
        }
    }
}
