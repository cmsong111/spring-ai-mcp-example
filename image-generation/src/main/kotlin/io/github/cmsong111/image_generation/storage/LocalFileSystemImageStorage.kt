package io.github.cmsong111.image_generation.storage

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * 로컬 파일 시스템 기반 이미지 저장소
 *
 * `{base-dir}/yyyy-MM-dd/{fileName}` 경로에 이미지를 저장합니다.
 */
@Component
class LocalFileSystemImageStorage(
    @Value("\${image.storage.local.base-dir:./generated-images}") baseDir: String,
) : ImageStorage {

    private val baseDir: Path = Path.of(baseDir).toAbsolutePath().normalize()

    override fun store(fileName: String, bytes: ByteArray, contentType: String): String {
        val storageKey = "${LocalDate.now()}/$fileName"
        val target = resolve(storageKey)
        Files.createDirectories(target.parent)
        Files.write(target, bytes)
        return storageKey
    }

    override fun load(storageKey: String): ByteArray {
        return Files.readAllBytes(resolve(storageKey))
    }

    private fun resolve(storageKey: String): Path {
        val path = baseDir.resolve(storageKey).normalize()
        require(path.startsWith(baseDir)) { "Invalid storage key: $storageKey" }
        return path
    }
}
