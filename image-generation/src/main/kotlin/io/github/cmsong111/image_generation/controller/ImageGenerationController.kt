package io.github.cmsong111.image_generation.controller

import io.github.cmsong111.image_generation.domain.ImageJobStatus
import io.github.cmsong111.image_generation.dto.ImageGenerationRequest
import io.github.cmsong111.image_generation.dto.ImageJobResponse
import io.github.cmsong111.image_generation.service.ImageGenerationException
import io.github.cmsong111.image_generation.service.ImageGenerationService
import io.github.cmsong111.image_generation.service.ImageJobService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/images")
class ImageGenerationController(
    private val imageGenerationService: ImageGenerationService,
    private val imageJobService: ImageJobService,
) {

    /**
     * 동기 이미지 생성 - 생성된 이미지 바이너리를 바로 응답합니다.
     * 예시: POST /api/images/generate { "prompt": "노을 지는 한강 위의 고양이", "aspectRatio": "16:9" }
     */
    @PostMapping("/generate")
    fun generate(@RequestBody request: ImageGenerationRequest): ResponseEntity<ByteArray> {
        val image = imageGenerationService.generate(request)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(image.mimeType))
            .body(image.bytes)
    }

    /**
     * 비동기 이미지 생성 작업 접수 - 작업 ID를 즉시 반환합니다(202 Accepted).
     * 예시: POST /api/images/jobs { "prompt": "개발자 블로그 썸네일, 미니멀한 일러스트", "aspectRatio": "16:9" }
     */
    @PostMapping("/jobs")
    fun submit(@RequestBody request: ImageGenerationRequest): ResponseEntity<ImageJobResponse> {
        val job = imageJobService.submit(request)
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ImageJobResponse.from(job))
    }

    /**
     * 작업 목록 조회 (최신순)
     */
    @GetMapping("/jobs")
    fun list(): List<ImageJobResponse> {
        return imageJobService.findAll().map(ImageJobResponse::from)
    }

    /**
     * 작업 상태 조회
     * 예시: GET /api/images/jobs/{jobId}
     */
    @GetMapping("/jobs/{jobId}")
    fun status(@PathVariable jobId: String): ResponseEntity<ImageJobResponse> {
        val job = imageJobService.find(jobId) ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(ImageJobResponse.from(job))
    }

    /**
     * 완료된 작업의 이미지 다운로드
     * 예시: GET /api/images/jobs/{jobId}/content
     */
    @GetMapping("/jobs/{jobId}/content")
    fun content(@PathVariable jobId: String): ResponseEntity<ByteArray> {
        val job = imageJobService.find(jobId) ?: return ResponseEntity.notFound().build()
        if (job.status != ImageJobStatus.COMPLETED) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build()
        }
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(job.mimeType ?: MediaType.IMAGE_PNG_VALUE))
            .body(imageJobService.loadContent(job))
    }

    @ExceptionHandler(ImageGenerationException::class)
    fun handleGenerationFailure(e: ImageGenerationException): ResponseEntity<Map<String, String?>> {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(mapOf("error" to e.message))
    }
}
