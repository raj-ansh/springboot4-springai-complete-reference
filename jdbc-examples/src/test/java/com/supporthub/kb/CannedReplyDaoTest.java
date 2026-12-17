package com.supporthub.kb;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JdbcTest
@Import(CannedReplyDao.class)
class CannedReplyDaoTest {

    @Autowired
    CannedReplyDao dao;

    @Test
    void readsRowsSeededByFlyway() {
        assertThat(dao.findAll())
                .extracting(CannedReply::shortcut)
                .containsExactly("invoice", "reset");
    }

    @Test
    void createReturnsGeneratedId() {
        long id = dao.create("refund", "Refunds take 5 to 7 working days.");
        assertThat(id).isPositive();
        assertThat(dao.findByShortcut("refund"))
                .get().extracting(CannedReply::id).isEqualTo(id);
    }

    @Test
    void usingAReplyIncrementsItsCounter() {
        assertThat(dao.use("reset")).get().asString().contains("Forgot password");
        dao.use("reset");
        assertThat(dao.findByShortcut("reset"))
                .get().extracting(CannedReply::useCount).isEqualTo(2);
        assertThat(dao.totalUses()).isEqualTo(2);
    }

    @Test
    void unknownShortcutIsEmpty() {
        assertThat(dao.use("nope")).isEmpty();
    }

    @Test
    void duplicateShortcutsAreTranslatedToSpringExceptions() {
        assertThatThrownBy(() -> dao.create("reset", "again"))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
