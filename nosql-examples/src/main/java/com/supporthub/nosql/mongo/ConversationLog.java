package com.supporthub.nosql.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The full conversation of one ticket stored as ONE document: the ticket's messages
 * are embedded, because they are always read together with their ticket and never
 * on their own. Embedding is the document-database equivalent of an aggregate.
 */
@Document("conversations")
public class ConversationLog {

    @Id
    private String id;

    @Indexed(unique = true)
    private long ticketId;

    @Indexed
    private String customerEmail;

    private List<String> labels = new ArrayList<>();

    @Field("messages")
    private List<Entry> entries = new ArrayList<>();

    @Version
    private Long version;

    public ConversationLog(long ticketId, String customerEmail) {
        this.ticketId = ticketId;
        this.customerEmail = customerEmail;
    }

    public void append(String author, Channel channel, String text) {
        entries.add(new Entry(author, channel, text, Instant.now()));
    }

    public void label(String label) {
        if (!labels.contains(label)) {
            labels.add(label);
        }
    }

    public String getId() { return id; }
    public long getTicketId() { return ticketId; }
    public String getCustomerEmail() { return customerEmail; }
    public List<String> getLabels() { return List.copyOf(labels); }
    public List<Entry> getEntries() { return List.copyOf(entries); }

    public enum Channel { WEB, EMAIL, CHAT, PHONE }

    /** An embedded sub-document. It has no id of its own. */
    public record Entry(String author, Channel channel, String text, Instant at) {
    }
}
