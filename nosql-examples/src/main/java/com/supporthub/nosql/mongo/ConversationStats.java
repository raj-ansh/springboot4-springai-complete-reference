package com.supporthub.nosql.mongo;

import com.supporthub.nosql.mongo.ConversationLog.Channel;
import com.supporthub.nosql.mongo.ConversationLog.Entry;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.group;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.project;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.sort;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.unwind;

/**
 * Operations a repository cannot express well: atomic in-place updates and
 * aggregation pipelines. {@link MongoTemplate} gives full access to MongoDB.
 */
@Service
public class ConversationStats {

    private final MongoTemplate mongo;

    public ConversationStats(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    /** Appends a message with $push, without reading the document first. */
    public void appendAtomically(long ticketId, String author, Channel channel, String text) {
        Entry entry = new Entry(author, channel, text, Instant.now());
        mongo.updateFirst(
                Query.query(Criteria.where("ticketId").is(ticketId)),
                new Update().push("messages", entry),
                ConversationLog.class);
    }

    /** Number of messages per channel across all conversations. */
    public List<ChannelCount> messagesPerChannel() {
        Aggregation pipeline = Aggregation.newAggregation(
                unwind("messages"),
                group("messages.channel").count().as("count"),
                project("count").and("_id").as("channel"),
                sort(Sort.Direction.DESC, "count"));
        return mongo.aggregate(pipeline, "conversations", ChannelCount.class)
                .getMappedResults();
    }

    public record ChannelCount(String channel, long count) {
    }
}
