package io.github.cmsong111.image_generation

import io.github.cmsong111.image_generation.storage.LocalFileSystemImageStorage
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class LocalFileSystemImageStorageTests {

    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `저장한 이미지를 저장소 키로 다시 읽을 수 있다`() {
        val storage = LocalFileSystemImageStorage(tempDir.toString())
        val bytes = byteArrayOf(1, 2, 3)

        val key = storage.store("sample.png", bytes, "image/png")

        assertThat(storage.load(key)).isEqualTo(bytes)
        assertThat(key).endsWith("/sample.png")
    }

    @Test
    fun `저장소 디렉터리 밖을 가리키는 키는 거부한다`() {
        val storage = LocalFileSystemImageStorage(tempDir.toString())

        assertThatThrownBy { storage.load("../../etc/passwd") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
