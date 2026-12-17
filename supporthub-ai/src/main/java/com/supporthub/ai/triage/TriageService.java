package com.supporthub.ai.triage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;

/**
 * Suggests a category, priority and summary for a new ticket. The suggestion is
 * advisory: agents can always change it, and uncertain results are flagged.
 */
@Service
public class TriageService {

    static final double CONFIDENCE_THRESHOLD = 0.6;

    private static final Logger log = LoggerFactory.getLogger(TriageService.class);

    private final ChatClient triage;

    public TriageService(@Qualifier("triageClient") ChatClient triage) {
        this.triage = triage;
    }

    public TriageDecision triage(String subject, String description) {
        TriageDecision decision;
        try {
            decision = triage.prompt()
                    .user(user -> user
                            .text("""
                                  Ticket subject: {subject}
                                  Ticket description:
                                  <ticket>
                                  {description}
                                  </ticket>
                                  """)
                            .param("subject", subject)
                            .param("description", description))
                    .call()
                    // On a schema violation, send the error back and ask again
                    // (up to three more calls), then give up with an exception.
                    .entity(TriageDecision.class, spec -> spec.validateSchema());
        }
        catch (JacksonException ex) {
            // The model's output is untrusted input: if it still does not match
            // the schema, hand the ticket to a person instead of failing the request.
            log.warn("Triage output could not be converted: {}", ex.getOriginalMessage());
            return TriageDecision.forHumanReview();
        }
        return decision.withConfidenceRule(CONFIDENCE_THRESHOLD);
    }
}
