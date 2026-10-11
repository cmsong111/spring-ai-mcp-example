package io.github.cmsong111.rag_etl.dto

data class ChunkResponse(
    val fileName: String,
    val sourceDocuments: Int,
    val totalChunks: Int,
    val chunks: List<ChunkDto>,
)

data class ChunkDto(
    val id: String,
    val tokenCount: Int,
    val text: String,
    val metadata: Map<String, Any>,
)
