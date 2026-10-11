package io.github.cmsong111.rag_etl.service

import org.springframework.ai.document.Document
import org.springframework.ai.document.DocumentReader
import org.springframework.ai.reader.ExtractedTextFormatter
import org.springframework.ai.reader.TextReader
import org.springframework.ai.reader.markdown.MarkdownDocumentReader
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig
import org.springframework.ai.reader.pdf.PagePdfDocumentReader
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig
import org.springframework.core.io.ByteArrayResource
import org.springframework.core.io.Resource
import org.springframework.stereotype.Component

/**
 * 확장자에 맞는 DocumentReader를 선택하여 원본 파일을 Document 목록으로 추출하는 Extract 단계
 */
@Component
class DocumentLoader {

    fun load(fileName: String, content: ByteArray): List<Document> {
        val resource = NamedByteArrayResource(content, fileName)
        return readerFor(fileName, resource).get()
    }

    fun sourceType(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "pdf"
        "md", "markdown" -> "markdown"
        "txt" -> "text"
        else -> throw IllegalArgumentException("지원하지 않는 파일 형식입니다: $fileName (pdf, md, txt 지원)")
    }

    private fun readerFor(fileName: String, resource: Resource): DocumentReader = when (sourceType(fileName)) {
        // 페이지 단위로 Document를 만들며 page_number, file_name 메타데이터를 자동으로 기록합니다.
        "pdf" -> PagePdfDocumentReader(
            resource,
            PdfDocumentReaderConfig.builder()
                .withPageTopMargin(0)
                .withPageExtractedTextFormatter(
                    ExtractedTextFormatter.builder()
                        .withNumberOfTopTextLinesToDelete(0)
                        .build()
                )
                .withPagesPerDocument(1)
                .build()
        )

        // 헤더/문단/코드블록 단위로 Document를 만들며 category, title 메타데이터를 기록합니다.
        "markdown" -> MarkdownDocumentReader(
            resource,
            MarkdownDocumentReaderConfig.builder()
                .withHorizontalRuleCreateDocument(true)
                .withIncludeCodeBlock(true)
                .withIncludeBlockquote(true)
                .withAdditionalMetadata("file_name", fileName)
                .build()
        )

        else -> TextReader(resource).apply {
            customMetadata["file_name"] = fileName
        }
    }

    /**
     * ByteArrayResource는 getFilename()이 null이라 Reader가 파일명 메타데이터를 남기지 못하므로 파일명을 보존합니다.
     */
    private class NamedByteArrayResource(
        content: ByteArray,
        private val name: String,
    ) : ByteArrayResource(content) {
        override fun getFilename(): String = name
    }
}
