package io.github.cmsong111.rag_etl

import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import java.io.ByteArrayOutputStream

/**
 * 테스트용 PDF를 PDFBox로 즉석 생성합니다. (Standard 14 폰트는 한글을 지원하지 않으므로 영문 사용)
 */
object TestPdfFactory {

    fun create(pages: List<List<String>>): ByteArray {
        PDDocument().use { document ->
            val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)
            pages.forEach { lines ->
                val page = PDPage()
                document.addPage(page)
                PDPageContentStream(document, page).use { stream ->
                    stream.beginText()
                    stream.setFont(font, 11f)
                    stream.setLeading(14f)
                    stream.newLineAtOffset(50f, 740f)
                    lines.forEach { line ->
                        stream.showText(line)
                        stream.newLine()
                    }
                    stream.endText()
                }
            }
            return ByteArrayOutputStream().use { output ->
                document.save(output)
                output.toByteArray()
            }
        }
    }

    /** 페이지마다 문장 n개로 이루어진 정책 문서를 생성합니다. */
    fun policyDocument(pageCount: Int, sentencesPerPage: Int): ByteArray {
        val pages = (1..pageCount).map { page ->
            (1..sentencesPerPage).map { sentence ->
                "Page $page rule $sentence: employees must follow the security policy for remote work."
            }
        }
        return create(pages)
    }
}
