package com.supporthub.ai.reply;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Retrieval-augmented generation: before calling the model, the
 * {@link QuestionAnswerAdvisor} searches the vector store for relevant knowledge-base
 * chunks and adds them to the prompt, so answers are grounded in SupportHub's own docs.
 */
@Service
public class ReplySuggestionService {

    private final ChatClient chat;
    private final QuestionAnswerAdvisor knowledgeBase;

    public ReplySuggestionService(@Qualifier("triageClient") ChatClient triageClient,
                                  VectorStore vectorStore) {
        this.chat = triageClient.mutate()
                .defaultSystem("""
                        You draft replies for support agents. Use only the context provided.
                        If the context does not contain the answer, reply exactly: NO_ANSWER.
                        """)
                .build();
        this.knowledgeBase = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().topK(3).similarityThreshold(0.3).build())
                .build();
    }

    public ReplySuggestion suggest(String customerQuestion) {
        ChatClientResponse response = chat.prompt()
                .user(customerQuestion)
                .advisors(knowledgeBase)
                .call()
                .chatClientResponse();

        @SuppressWarnings("unchecked")
        List<Document> used = (List<Document>) response.context()
                .getOrDefault(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS, List.of());
        List<String> sources = used.stream()
                .map(d -> String.valueOf(d.getMetadata().get("source")))
                .distinct()
                .toList();
        String draft = response.chatResponse().getResult().getOutput().getText();
        return new ReplySuggestion(draft, sources);
    }
}
