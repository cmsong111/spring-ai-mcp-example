package io.github.cmsong111.rag_etl.controller

import io.github.cmsong111.rag_etl.dto.ChunkResponse
import io.github.cmsong111.rag_etl.dto.ChunkingOptions
import io.github.cmsong111.rag_etl.service.EtlService
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/etl")
class EtlController(
    private val etlService: EtlService
) {

    /**
     * 업로드한 문서(pdf, md, txt)를 청크 목록으로 변환하여 반환합니다.
     *
     * 예시: curl -F "file=@handbook.pdf" "http://localhost:8093/api/etl/chunks?chunkSize=300&overlapTokens=50&department=HR"
     */
    @PostMapping("/chunks", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun chunk(
        @RequestPart file: MultipartFile,
        @RequestParam(defaultValue = "800") chunkSize: Int,
        @RequestParam(defaultValue = "0") overlapTokens: Int,
        @RequestParam(defaultValue = "350") minChunkSizeChars: Int,
        @RequestParam(required = false) department: String?,
        @RequestParam(required = false) author: String?,
        @RequestParam(defaultValue = "false") enrichKeywords: Boolean,
    ): ResponseEntity<ChunkResponse> {
        val fileName = file.originalFilename ?: "uploaded.txt"
        val options = ChunkingOptions(
            chunkSize = chunkSize,
            overlapTokens = overlapTokens,
            minChunkSizeChars = minChunkSizeChars,
            department = department,
            author = author,
            enrichKeywords = enrichKeywords,
        )
        return ResponseEntity.ok(etlService.process(fileName, file.bytes, options))
    }

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleUnsupported(e: IllegalArgumentException): ResponseEntity<Map<String, String?>> {
        return ResponseEntity.badRequest().body(mapOf("error" to e.message))
    }
}
