package com.supporthub.kb;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Hand-written SQL with {@link JdbcClient}: full control over every statement,
 * no mapping magic, and still no JDBC boilerplate (connections, statements,
 * result sets and exception translation are handled for you).
 */
@Repository
public class CannedReplyDao {

    private final JdbcClient jdbc;

    public CannedReplyDao(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Rows map onto the record's constructor by column name (use_count -> useCount). */
    public List<CannedReply> findAll() {
        return jdbc.sql("""
                        select id, shortcut, text, use_count
                        from canned_reply order by shortcut
                        """)
                   .query(CannedReply.class)
                   .list();
    }

    public Optional<CannedReply> findByShortcut(String shortcut) {
        return jdbc.sql("""
                        select id, shortcut, text, use_count
                        from canned_reply where shortcut = :shortcut
                        """)
                   .param("shortcut", shortcut)
                   .query(CannedReply.class)
                   .optional();
    }

    /** Inserts a row and returns the database-generated id. */
    public long create(String shortcut, String text) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("insert into canned_reply (shortcut, text) values (:shortcut, :text)")
            .param("shortcut", shortcut)
            .param("text", text)
            .update(keys, "id");
        return keys.getKeyAs(Long.class);
    }

    /**
     * Uses a reply: reads it and increments its counter atomically in SQL
     * ("use_count = use_count + 1"), which is safe under concurrent use.
     */
    @Transactional
    public Optional<String> use(String shortcut) {
        int updated = jdbc.sql("""
                                update canned_reply set use_count = use_count + 1
                                where shortcut = :s
                                """)
                          .param("s", shortcut)
                          .update();
        return updated == 0 ? Optional.empty()
                            : findByShortcut(shortcut).map(CannedReply::text);
    }

    /** A scalar query. */
    public int totalUses() {
        return jdbc.sql("select coalesce(sum(use_count), 0) from canned_reply")
                   .query(Integer.class)
                   .single();
    }
}
