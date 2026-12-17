package com.supporthub.ticket;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A customer support request. The entity protects its own rules: status changes go
 * through {@link #moveTo(Status)}, and comments are added through {@link #addComment}.
 */
@Entity
@Table(name = "tickets")
@EntityListeners(AuditingEntityListener.class)
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String subject;

    @Column(nullable = false, length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.OPEN;

    @Column(name = "requester_email", nullable = false, length = 254)
    private String requesterEmail;

    @Column(length = 64)
    private String assignee;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", length = 64, updatable = false)
    private String createdBy;

    @Version
    private long version;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<Comment> comments = new ArrayList<>();

    /** Required by JPA. Application code uses the public constructor. */
    protected Ticket() {
    }

    public Ticket(String subject, String description, Priority priority,
                  Category category, String requesterEmail) {
        this.subject = Objects.requireNonNull(subject, "subject");
        this.description = Objects.requireNonNull(description, "description");
        this.priority = Objects.requireNonNull(priority, "priority");
        this.category = Objects.requireNonNull(category, "category");
        this.requesterEmail = Objects.requireNonNull(requesterEmail, "requesterEmail");
    }

    public void assignTo(String agentUsername) {
        this.assignee = Objects.requireNonNull(agentUsername, "agentUsername");
        if (status == Status.OPEN) {
            moveTo(Status.IN_PROGRESS);
        }
    }

    public void moveTo(Status next) {
        if (!status.canMoveTo(next)) {
            throw new IllegalTicketTransitionException(id, status, next);
        }
        this.status = next;
    }

    public Comment addComment(String author, String body) {
        Comment comment = new Comment(this, author, body);
        comments.add(comment);
        return comment;
    }

    public void changePriority(Priority newPriority) {
        this.priority = Objects.requireNonNull(newPriority, "newPriority");
    }

    public boolean isActive() {
        return Status.ACTIVE.contains(status);
    }

    public Long getId() { return id; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public Priority getPriority() { return priority; }
    public Category getCategory() { return category; }
    public Status getStatus() { return status; }
    public String getRequesterEmail() { return requesterEmail; }
    public String getAssignee() { return assignee; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public long getVersion() { return version; }
    public List<Comment> getComments() { return Collections.unmodifiableList(comments); }
}
