package com.supporthub.kb;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jdbc.test.autoconfigure.DataJdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJdbcTest
@Import(JdbcConfig.class)
class ArticleRepositoryTest {

    @Autowired
    ArticleRepository articles;

    @Test
    void savesAndLoadsTheWholeAggregate() {
        Article article = new Article("reset-password", "Resetting your password",
                                      "Use the Forgot password link.");
        article.tag("Account");
        article.tag("password");
        Article saved = articles.save(article);

        Article loaded = articles.findBySlug("reset-password").orElseThrow();
        assertThat(loaded.getId()).isEqualTo(saved.getId());
        assertThat(loaded.tagNames()).containsExactlyInAnyOrder("account", "password");
        assertThat(loaded.getCreatedAt()).isNotNull();
    }

    @Test
    void customSqlQueryFindsPublishedArticlesByTag() {
        Article a = new Article("invoices", "Downloading invoices", "Billing > History.");
        a.tag("billing");
        a.publish();
        Article b = new Article("draft", "Draft billing article", "Not ready.");
        b.tag("billing");
        articles.saveAll(java.util.List.of(a, b));

        assertThat(articles.findPublishedByTag("billing"))
                .extracting(Article::getSlug)
                .containsExactly("invoices");
    }

    @Test
    void staleUpdatesAreRejectedByOptimisticLocking() {
        Article saved = articles.save(new Article("sso", "Single sign-on", "Ask your admin."));
        Article first = articles.findById(saved.getId()).orElseThrow();
        Article second = articles.findById(saved.getId()).orElseThrow();

        first.publish();
        articles.save(first);

        second.tag("security");
        assertThatThrownBy(() -> articles.save(second))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }
}
