package com.supporthub.kb;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ArticleRepository extends ListCrudRepository<Article, Long> {

    Optional<Article> findBySlug(String slug);

    List<Article> findByPublishedTrueOrderByTitle();

    /** Spring Data JDBC derives simple queries; anything else is written in SQL. */
    @Query("""
            select a.* from article a
            join article_tag t on t.article = a.id
            where t.name = :tag and a.published = true
            order by a.title
            """)
    List<Article> findPublishedByTag(@Param("tag") String tag);
}
