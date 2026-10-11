package io.github.cmsong111.image_generation.service

import io.github.cmsong111.image_generation.domain.ImageJobRepository
import io.github.cmsong111.image_generation.storage.ImageStorage
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener

/**
 * 이미지 생성 작업 처리기
 *
 * - `@TransactionalEventListener`: 작업 접수 트랜잭션이 커밋된 뒤에만 실행되어, 아직 저장되지 않은 작업을 읽는 문제를 막습니다.
 * - `@Async`: 긴 생성 시간을 `imageGenerationExecutor` 스레드 풀로 격리합니다.
 */
@Component
class ImageJobWorker(
    private val imageGenerationService: ImageGenerationService,
    private val imageStorage: ImageStorage,
    private val imageJobRepository: ImageJobRepository,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    @Async("imageGenerationExecutor")
    @TransactionalEventListener
    fun handle(event: ImageJobSubmittedEvent) {
        val job = imageJobRepository.findById(event.jobId).orElseThrow()
        job.start()
        imageJobRepository.save(job)

        try {
            val image = imageGenerationService.generate(event.request)
            val storageKey = imageStorage.store("${job.id}.${extensionOf(image.mimeType)}", image.bytes, image.mimeType)
            job.complete(storageKey, image.mimeType)
            log.info("Image job {} completed: {} ({} bytes)", job.id, storageKey, image.bytes.size)
        } catch (e: Exception) {
            log.warn("Image job {} failed", job.id, e)
            job.fail(e.message ?: e.javaClass.simpleName)
        }
        imageJobRepository.save(job)
    }

    private fun extensionOf(mimeType: String): String = when (mimeType) {
        "image/jpeg" -> "jpg"
        "image/webp" -> "webp"
        else -> "png"
    }
}
