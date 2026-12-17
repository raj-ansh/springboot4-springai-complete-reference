package com.supporthub.kb;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.MappedCollection;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A knowledge-base article: the root of an aggregate that also owns its tags.
 * Spring Data JDBC always loads and saves the whole aggregate. There is no lazy
 * loading, no dirty checking and no session: what you save is what is stored.
 * <p>
 * Table and column names are derived (ARTICLE, ARTICLE_TAG, CREATED_AT...). Derived
 * names follow the database dialect's case rules; explicit names such as
 * {@code @Table("article")} are quoted exactly as written, which breaks on
 * databases that upper-case unquoted identifiers (H2).
 */
public class Article {

    @Id
    private Long id;
    private String slug;
    private String title;
    private String body;
    private boolean published;
    @Version
    private Integer version;
    @CreatedDate
    private Instant createdAt;

    @MappedCollection
    private Set<ArticleTag> tags = new HashSet<>();

    public Article(String slug, String title, String body) {
        this.slug = slug;
        this.title = title;
        this.body = body;
    }

    public void tag(String name) {
        tags.add(new ArticleTag(name.toLowerCase()));
    }

    public void publish() {
        this.published = true;
    }

    public Set<String> tagNames() {
        return tags.stream().map(ArticleTag::name).collect(Collectors.toUnmodifiableSet());
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public boolean isPublished() { return published; }
    public Integer getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }

    /** Value object stored in ARTICLE_TAG, keyed by the ARTICLE column. */
    public record ArticleTag(String name) {
    }
}
