package io.github.cmsong111.multimodal

import io.github.cmsong111.multimodal.service.MultimodalService
import io.github.cmsong111.multimodal.support.MediaFile
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.io.ClassPathResource
import org.springframework.util.MimeType
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class MultimodalIntegrationTests {

    @Autowired
    private lateinit var multimodalService: MultimodalService

    @Test
    fun `영수증 이미지 비전 분석 검증`() {
        val image = MediaFile("receipt.png", MimeType.valueOf("image/png"), renderReceiptPng())

        val receipt = multimodalService.analyzeReceipt(image)

        println("=== [Multimodal] Receipt ===")
        println(receipt)
        println("============================")

        assertThat(receipt.storeName).containsIgnoringCase("Spring")
        assertThat(receipt.items).hasSize(3)
        assertThat(receipt.totalAmount).isEqualTo(17_500)
    }

    @Test
    fun `회의 녹음 오디오 요약 검증`() {
        // src/test/resources/samples/meeting.wav: macOS `say` 한국어 음성으로 생성한 약 20초 분량의 회의 녹음
        val bytes = ClassPathResource("samples/meeting.wav").contentAsByteArray
        val audio = MediaFile("meeting.wav", MimeType.valueOf("audio/wav"), bytes)

        val minutes = multimodalService.summarizeMeeting(audio)

        println("=== [Multimodal] Meeting Minutes ===")
        println(minutes)
        println("====================================")

        assertThat(minutes.summary).isNotBlank()
        assertThat(minutes.actionItems).isNotEmpty
        assertThat(minutes.decisions.joinToString() + minutes.summary).contains("금요일")
    }

    /**
     * 테스트용 영수증 이미지를 Java2D로 렌더링합니다. (폰트 의존성을 줄이기 위해 영문으로 작성)
     */
    private fun renderReceiptPng(): ByteArray {
        val lines = listOf(
            "SPRING CAFE",
            "2026-10-11 09:30",
            "--------------------------------",
            "Americano      2 x 4,500   9,000",
            "Cafe Latte     1 x 5,000   5,000",
            "Bagel          1 x 3,500   3,500",
            "--------------------------------",
            "TOTAL (KRW)              17,500",
        )
        val image = BufferedImage(480, 60 + lines.size * 36, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.color = Color.WHITE
        g.fillRect(0, 0, image.width, image.height)
        g.color = Color.BLACK
        g.font = Font(Font.MONOSPACED, Font.BOLD, 20)
        lines.forEachIndexed { index, line -> g.drawString(line, 24, 50 + index * 36) }
        g.dispose()

        return ByteArrayOutputStream().use { out ->
            ImageIO.write(image, "png", out)
            out.toByteArray()
        }
    }
}
