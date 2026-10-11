package io.github.cmsong111.image_generation.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import java.time.Instant
import java.util.UUID

/**
 * 이미지 생성 작업의 메타데이터
 *
 * 이미지 바이너리는 [io.github.cmsong111.image_generation.storage.ImageStorage]에 저장하고,
 * DB에는 저장 위치(storageKey)와 상태만 기록합니다.
 */
@Entity
class ImageJob(
    id: String = UUID.randomUUID().toString(),
    prompt: String,
    aspectRatio: String,
    createdAt: Instant = Instant.now(),
) {
    @Id
    val id: String = id

    @Column(columnDefinition = "TEXT")
    val prompt: String = prompt

    @Column
    val aspectRatio: String = aspectRatio

    @Enumerated(EnumType.STRING)
    var status: ImageJobStatus = ImageJobStatus.PENDING
        protected set

    @Column
    var storageKey: String? = null
        protected set

    @Column
    var mimeType: String? = null
        protected set

    @Column(columnDefinition = "TEXT")
    var errorMessage: String? = null
        protected set

    @Column
    val createdAt: Instant = createdAt

    @Column
    var completedAt: Instant? = null
        protected set

    fun start() {
        status = ImageJobStatus.RUNNING
    }

    fun complete(storageKey: String, mimeType: String) {
        this.storageKey = storageKey
        this.mimeType = mimeType
        status = ImageJobStatus.COMPLETED
        completedAt = Instant.now()
    }

    fun fail(errorMessage: String) {
        this.errorMessage = errorMessage
        status = ImageJobStatus.FAILED
        completedAt = Instant.now()
    }
}
