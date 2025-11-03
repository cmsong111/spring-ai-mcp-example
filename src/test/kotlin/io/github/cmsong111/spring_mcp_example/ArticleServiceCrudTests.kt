package io.github.cmsong111.spring_mcp_example

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.transaction.annotation.Transactional

@SpringBootTest
@Transactional
class ArticleServiceCrudTests @Autowired constructor(
    private val articleService: ArticleService,
    private val articleRepository: ArticleRepository
) {

    @Test
    fun `crud flow`() {
        // create
        val created = articleService.createArticle(
            ArticleCreateForm(
                title = "Title 1",
                content = "Content 1",
                author = "Author 1"
            )
        )

        assertThat(created.id).isGreaterThan(0)

        // get
        val fetched = articleService.getArticle(created.id)
        assertThat(fetched).isNotNull
        assertThat(fetched!!.title).isEqualTo("Title 1")

        // list
        val list = articleService.listArticles()
        assertThat(list).isNotEmpty

        // update
        val updated = articleService.updateArticle(ArticleUpdateForm(
            id = created.id,
            title = "Updated Title",
            content = "Updated Content"
        ))
        assertThat(updated.title).isEqualTo("Updated Title")

        // delete
        val deleted = articleService.deleteArticle(created.id)
        assertThat(deleted).isTrue
        assertThat(articleRepository.existsById(created.id)).isFalse
    }
}

