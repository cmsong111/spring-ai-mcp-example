package io.github.cmsong111.multimodal.service

import io.github.cmsong111.multimodal.dto.MeetingMinutes
import io.github.cmsong111.multimodal.dto.Receipt
import io.github.cmsong111.multimodal.support.MediaFile
import org.springframework.ai.chat.client.ChatClient
import org.springframework.stereotype.Service

@Service
class MultimodalService(
    private val chatClient: ChatClient
) {

    /**
     * 이미지 + 질문 → 자유 형식 답변
     */
    fun describeImage(image: MediaFile, question: String): String {
        return chatClient.prompt()
            .user { user ->
                user.text(question)
                    .media(image.toMedia())
            }
            .call()
            .content() ?: ""
    }

    /**
     * 영수증 이미지 → [Receipt] DTO (비전 + Structured Output)
     *
     * 별도의 OCR 엔진 없이 Gemini가 이미지를 직접 읽고, `entity()`가 응답을 DTO로 변환합니다.
     */
    fun analyzeReceipt(image: MediaFile): Receipt {
        return chatClient.prompt()
            .user { user ->
                user.text(
                    """
                    첨부한 영수증 이미지에서 상호명, 결제 일시, 품목(이름/수량/단가/금액), 최종 결제 금액, 통화를 추출하세요.
                    금액은 통화 기호와 쉼표를 제외한 정수로 표기하세요.
                    """.trimIndent()
                ).media(image.toMedia())
            }
            .call()
            .entity(Receipt::class.java)
            ?: throw IllegalStateException("영수증 분석 결과가 비어 있습니다.")
    }

    /**
     * 회의 녹음 오디오 → [MeetingMinutes] DTO (오디오 + Structured Output)
     *
     * STT 엔진을 거치지 않고 Gemini가 음성을 직접 듣고 요약/결정 사항/액션 아이템을 추출합니다.
     */
    fun summarizeMeeting(audio: MediaFile): MeetingMinutes {
        return chatClient.prompt()
            .user { user ->
                user.text(
                    """
                    첨부한 회의 녹음을 듣고 회의록을 작성하세요.
                    요약, 참석자, 결정 사항, 담당자와 기한이 있는 액션 아이템을 한국어로 정리하세요.
                    """.trimIndent()
                ).media(audio.toMedia())
            }
            .call()
            .entity(MeetingMinutes::class.java)
            ?: throw IllegalStateException("회의록 생성 결과가 비어 있습니다.")
    }
}
