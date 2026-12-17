package com.supporthub.nosql.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends MongoRepository<ConversationLog, String> {

    Optional<ConversationLog> findByTicketId(long ticketId);

    /** Matches documents whose "labels" array contains the value. */
    List<ConversationLog> findByLabelsContaining(String label);

    /** Queries inside embedded documents with a JSON query. */
    @Query("{ 'messages.channel': ?0 }")
    List<ConversationLog> findWithMessagesOnChannel(ConversationLog.Channel channel);
}
