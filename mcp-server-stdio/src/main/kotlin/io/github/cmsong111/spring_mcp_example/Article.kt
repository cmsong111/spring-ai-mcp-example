package io.github.cmsong111.spring_mcp_example

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import java.time.Instant

@Entity
class Article(
    id: Long = 0L,
    title: String,
    content: String,
    author: String,
    createdAt: Instant = Instant.now(),
    updatedAt: Instant = Instant.now(),
) {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    val id: Long = id

    @Column
    var title: String = title
        protected set

    @Column(columnDefinition = "TEXT")
    var content: String = content
        protected set

    @Column
    var author: String = author
        protected set

    @Column
    val createdAt = createdAt

    @Column
    var updatedAt = updatedAt
        protected set


    fun update(
        title: String,
        content: String,
    ) {
        this.title = title
        this.content = content
        updatedAt = Instant.now()
    }

    companion object {
        fun create(
            title: String,
            content: String,
            author: String,
        ): Article {
            return Article(
                title = title,
                content = content,
                author = author,
            )
        }
    }
}
