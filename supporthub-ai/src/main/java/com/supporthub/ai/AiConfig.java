package com.supporthub.ai;

import com.supporthub.ai.advisor.PiiRedactionAdvisor;
import com.supporthub.ai.chat.TicketTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * One {@link ChatClient} per job. Each client has its own system prompt, options and
 * advisors, built from the auto-configured {@link ChatClient.Builder}.
 */
@Configuration
public class AiConfig {

    /** Classification wants repeatable answers, so temperature is 0. */
    @Bean
    ChatClient triageClient(ChatClient.Builder builder,
                            @Value("classpath:prompts/triage-system.st") Resource system) {
        return builder.clone()
                .defaultSystem(system)
                .defaultOptions(ChatOptions.builder().temperature(0.0))
                .defaultAdvisors(new PiiRedactionAdvisor())
                .build();
    }

    /**
     * The conversational assistant: memory, tools, PII redaction and logging.
     * Portable options set here are merged into the provider's own options type
     * (for example OpenAiChatOptions), which also carries the tool definitions.
     */
    @Bean
    ChatClient assistantClient(ChatClient.Builder builder, SessionService sessions,
            TicketTools tools,
            @Value("classpath:prompts/assistant-system.st") Resource system) {
        List<Advisor> advisors = new ArrayList<>();
        advisors.add(new PiiRedactionAdvisor());
        advisors.addAll(SessionAdvisors.builder(sessions)
                .memory(memory -> memory.eventFilter(EventFilter.lastN(20)))
                .build());
        advisors.add(new SimpleLoggerAdvisor());
        return builder.clone()
                .defaultSystem(system)
                .defaultOptions(ChatOptions.builder().temperature(0.3))
                .defaultTools(tools)
                .defaultAdvisors(advisors)
                .build();
    }

    /**
     * Stores conversations as sessions, in memory, for seven days. Use the JDBC
     * session repository (spring-ai-starter-model-session-jdbc) to keep them
     * across restarts and share them between instances.
     */
    @Bean
    SessionService sessionService() {
        return DefaultSessionService.builder()
                .sessionRepository(InMemorySessionRepository.builder().build())
                .defaultTimeToLive(Duration.ofDays(7))
                .build();
    }

    /**
     * An in-memory vector store, ideal for learning and tests. In production use a
     * persistent store such as PgVector (spring-ai-starter-vector-store-pgvector).
     */
    @Bean
    VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }
}
