package io.github.cmsong111.multimodal

import io.github.cmsong111.multimodal.support.MediaFile
import io.github.cmsong111.multimodal.support.UnsupportedMediaException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockMultipartFile

class MediaFileTests {

    @Test
    fun `브라우저가 보낸 MIME 별칭을 Gemini 표기로 정규화한다`() {
        assertThat(MediaFile.resolveMimeType("audio/mpeg", "meeting.mp3")).isEqualTo("audio/mp3")
        assertThat(MediaFile.resolveMimeType("image/jpg", "receipt.jpg")).isEqualTo("image/jpeg")
        assertThat(MediaFile.resolveMimeType("audio/x-wav; charset=binary", "a.wav")).isEqualTo("audio/wav")
    }

    @Test
    fun `Content-Type이 없거나 octet-stream이면 확장자로 추론한다`() {
        assertThat(MediaFile.resolveMimeType(null, "receipt.PNG")).isEqualTo("image/png")
        assertThat(MediaFile.resolveMimeType("application/octet-stream", "meeting.flac")).isEqualTo("audio/flac")
    }

    @Test
    fun `이미지 엔드포인트에 오디오 파일을 올리면 거부한다`() {
        val file = MockMultipartFile("file", "meeting.mp3", "audio/mpeg", byteArrayOf(1, 2, 3))

        assertThatThrownBy { MediaFile.image(file) }
            .isInstanceOf(UnsupportedMediaException::class.java)
            .hasMessageContaining("지원하지 않는 파일 형식")
    }

    @Test
    fun `빈 파일은 거부한다`() {
        val file = MockMultipartFile("file", "receipt.png", "image/png", ByteArray(0))

        assertThatThrownBy { MediaFile.image(file) }.isInstanceOf(UnsupportedMediaException::class.java)
    }
}
