package com.supporthub.ai.chat;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * A multi-turn assistant. The conversation id selects the session (its memory); the customer's
 * email travels in the tool context so tools can enforce ownership.
 */
@Service
public class SupportChatService {

    private final ChatClient assistant;

    public SupportChatService(@Qualifier("assistantClient") ChatClient assistant) {
        this.assistant = assistant;
    }

    public String chat(String conversationId, String customerEmail, String message) {
        return assistant.prompt()
                .user(message)
                .advisors(SessionAdvisors.session(conversationId))
                .toolContext(Map.of(TicketTools.CUSTOMER_EMAIL, customerEmail))
                .call()
                .content();
    }

    /** Token-by-token streaming for a responsive chat UI. */
    public Flux<String> stream(String conversationId, String customerEmail, String message) {
        return assistant.prompt()
                .user(message)
                .advisors(SessionAdvisors.session(conversationId))
                .toolContext(Map.of(TicketTools.CUSTOMER_EMAIL, customerEmail))
                .stream()
                .content();
    }
}
