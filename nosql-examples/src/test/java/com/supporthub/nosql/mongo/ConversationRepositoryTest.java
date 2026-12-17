package com.supporthub.nosql.mongo;

import com.supporthub.nosql.mongo.ConversationLog.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs against a real MongoDB in Docker. {@code @ServiceConnection} tells Spring Boot
 * to connect to the container, so no connection properties are needed.
 */
@DataMongoTest(properties = "spring.data.mongodb.auto-index-creation=true")
@Testcontainers
@Import(ConversationStats.class)
class ConversationRepositoryTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    @Autowired ConversationRepository conversations;
    @Autowired ConversationStats stats;

    @BeforeEach
    void clean() {
        conversations.deleteAll();
    }

    @Test
    void storesTheConversationAsOneDocument() {
        ConversationLog log = new ConversationLog(101, "carla@customer.example");
        log.append("carla@customer.example", Channel.WEB, "My invoice is missing.");
        log.append("arjun@supporthub.example", Channel.EMAIL, "Sent it again.");
        log.label("billing");
        conversations.save(log);

        ConversationLog loaded = conversations.findByTicketId(101).orElseThrow();
        assertThat(loaded.getEntries()).extracting(ConversationLog.Entry::text)
                .containsExactly("My invoice is missing.", "Sent it again.");
        assertThat(conversations.findByLabelsContaining("billing")).hasSize(1);
        assertThat(conversations.findWithMessagesOnChannel(Channel.EMAIL)).hasSize(1);
    }

    @Test
    void atomicPushAndAggregation() {
        ConversationLog log = new ConversationLog(202, "dana@customer.example");
        log.append("dana@customer.example", Channel.CHAT, "Hello?");
        conversations.save(log);

        stats.appendAtomically(202, "arjun@supporthub.example", Channel.CHAT, "Hi Dana!");
        stats.appendAtomically(202, "arjun@supporthub.example", Channel.EMAIL, "See summary.");

        assertThat(conversations.findByTicketId(202).orElseThrow().getEntries()).hasSize(3);
        assertThat(stats.messagesPerChannel()).first()
                .isEqualTo(new ConversationStats.ChannelCount("CHAT", 2));
    }

    @Test
    void uniqueIndexPreventsTwoLogsForOneTicket() {
        conversations.save(new ConversationLog(303, "ana@customer.example"));
        var duplicate = new ConversationLog(303, "ben@customer.example");
        assertThatThrownBy(() -> conversations.save(duplicate))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
