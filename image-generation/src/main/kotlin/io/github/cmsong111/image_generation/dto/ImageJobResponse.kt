package io.github.cmsong111.image_generation.dto

import io.github.cmsong111.image_generation.domain.ImageJob
import io.github.cmsong111.image_generation.domain.ImageJobStatus
import java.time.Instant

data class ImageJobResponse(
    val jobId: String,
    val status: ImageJobStatus,
    val prompt: String,
    val aspectRatio: String,
    val mimeType: String?,
    val contentUrl: String?,
    val errorMessage: String?,
    val createdAt: Instant,
    val completedAt: Instant?,
) {
    companion object {
        fun from(job: ImageJob): ImageJobResponse {
            return ImageJobResponse(
                jobId = job.id,
                status = job.status,
                prompt = job.prompt,
                aspectRatio = job.aspectRatio,
                mimeType = job.mimeType,
                contentUrl = if (job.status == ImageJobStatus.COMPLETED) "/api/images/jobs/${job.id}/content" else null,
                errorMessage = job.errorMessage,
                createdAt = job.createdAt,
                completedAt = job.completedAt,
            )
        }
    }
}
