package com.supporthub.ai.web;

import com.supporthub.ai.chat.SupportChatService;
import com.supporthub.ai.reply.ReplySuggestion;
import com.supporthub.ai.reply.ReplySuggestionService;
import com.supporthub.ai.triage.TriageDecision;
import com.supporthub.ai.triage.TriageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * HTTP endpoints for the AI features. In SupportHub these sit behind the same
 * OAuth 2 resource-server security as the rest of the API (Chapters 8 and 12);
 * this module leaves security out to keep the AI code in focus.
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final TriageService triage;
    private final ReplySuggestionService replies;
    private final SupportChatService chat;

    public AiController(TriageService triage, ReplySuggestionService replies,
                        SupportChatService chat) {
        this.triage = triage;
        this.replies = replies;
        this.chat = chat;
    }

    public record TriageRequest(@NotBlank @Size(max = 120) String subject,
                                @NotBlank @Size(max = 4000) String description) {
    }

    @PostMapping("/triage")
    public TriageDecision triage(@Valid @RequestBody TriageRequest request) {
        return triage.triage(request.subject(), request.description());
    }

    public record QuestionRequest(@NotBlank @Size(max = 2000) String question) {
    }

    @PostMapping("/reply-suggestions")
    public ReplySuggestion suggest(@Valid @RequestBody QuestionRequest request) {
        return replies.suggest(request.question());
    }

    public record ChatRequest(@NotBlank @Email String customerEmail,
                              @NotBlank @Size(max = 2000) String message) {
    }

    public record ChatReply(String reply) {
    }

    @PostMapping("/chat/{conversationId}")
    public ChatReply chat(@PathVariable String conversationId,
                          @Valid @RequestBody ChatRequest request) {
        return new ChatReply(
                chat.chat(conversationId, request.customerEmail(), request.message()));
    }

    @PostMapping(path = "/chat/{conversationId}/stream",
                 produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@PathVariable String conversationId,
                               @Valid @RequestBody ChatRequest request) {
        return chat.stream(conversationId, request.customerEmail(), request.message());
    }
}
