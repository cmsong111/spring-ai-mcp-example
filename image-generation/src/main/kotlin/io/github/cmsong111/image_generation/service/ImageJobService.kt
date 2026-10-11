package io.github.cmsong111.image_generation.service

import io.github.cmsong111.image_generation.domain.ImageJob
import io.github.cmsong111.image_generation.domain.ImageJobRepository
import io.github.cmsong111.image_generation.dto.ImageGenerationRequest
import io.github.cmsong111.image_generation.storage.ImageStorage
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 이미지 생성 작업 접수/조회 서비스
 *
 * 작업을 DB에 PENDING 상태로 저장한 뒤 이벤트만 발행하고 즉시 반환합니다.
 * 실제 생성은 [ImageJobWorker]가 트랜잭션 커밋 이후 별도 스레드에서 수행합니다.
 */
@Service
class ImageJobService(
    private val imageJobRepository: ImageJobRepository,
    private val imageStorage: ImageStorage,
    private val eventPublisher: ApplicationEventPublisher,
) {

    @Transactional
    fun submit(request: ImageGenerationRequest): ImageJob {
        val job = imageJobRepository.save(ImageJob(prompt = request.prompt, aspectRatio = request.aspectRatio))
        eventPublisher.publishEvent(ImageJobSubmittedEvent(job.id, request))
        return job
    }

    @Transactional(readOnly = true)
    fun find(jobId: String): ImageJob? = imageJobRepository.findById(jobId).orElse(null)

    @Transactional(readOnly = true)
    fun findAll(): List<ImageJob> = imageJobRepository.findAllByOrderByCreatedAtDesc()

    fun loadContent(job: ImageJob): ByteArray {
        val storageKey = checkNotNull(job.storageKey) { "아직 완료되지 않은 작업입니다: ${job.id}" }
        return imageStorage.load(storageKey)
    }
}

data class ImageJobSubmittedEvent(
    val jobId: String,
    val request: ImageGenerationRequest,
)
