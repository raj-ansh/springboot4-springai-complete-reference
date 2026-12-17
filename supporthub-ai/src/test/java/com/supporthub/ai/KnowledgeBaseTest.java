package com.supporthub.ai;

import com.supporthub.ai.kb.KnowledgeBaseIngestor;
import com.supporthub.ai.reply.ReplySuggestion;
import com.supporthub.ai.reply.ReplySuggestionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@AiTest
class KnowledgeBaseTest {

    @Autowired ScriptedChatModel model;
    @Autowired ReplySuggestionService replies;
    @Autowired VectorStore vectorStore;
    @Autowired KnowledgeBaseIngestor ingestor;

    @BeforeEach
    void reset() {
        model.reset();
    }

    @Test
    void ingestedArticlesCanBeFoundBySimilarity() {
        var request = SearchRequest.builder()
                .query("single sign-on with Okta").topK(1).build();

        Document best = vectorStore.similaritySearch(request).getFirst();

        assertThat(best.getMetadata()).containsEntry("source", "sso.md");
        assertThat(best.getScore()).isBetween(0.3, 1.0);
    }

    @Test
    void ragAddsRetrievedKnowledgeToThePromptAndReportsSources() {
        model.reply("Open the sign-in page and choose Forgot password; "
                + "the link is valid for 30 minutes.");

        ReplySuggestion suggestion = replies.suggest("How do I reset my forgotten password?");

        assertThat(suggestion.sources()).containsExactly("password-reset.md");
        assertThat(model.lastUserText())
                .startsWith("How do I reset my forgotten password?")
                .contains("Context information is below")
                .contains("valid for 30 minutes");
        assertThat(suggestion.draft()).contains("Forgot password");
    }

    @Test
    void withoutRelevantKnowledgeTheContextIsEmpty() {
        model.reply("NO_ANSWER");

        ReplySuggestion suggestion = replies.suggest("Can I pay with cryptocurrency?");

        assertThat(suggestion.sources()).isEmpty();
        assertThat(model.lastUserText())
                .contains("---------------------\n---------------------");
        assertThat(model.lastPrompt().getSystemMessage().getText())
                .contains("reply exactly: NO_ANSWER");
    }

    @Test
    void chunksCarryMetadataFromTheReaderAndTheSplitter() {
        Document chunk = everything().stream()
                .filter(d -> "sso.md".equals(d.getMetadata().get("source")))
                .findFirst().orElseThrow();

        assertThat(chunk.getMetadata())
                .containsEntry("title", "Single sign-on (SSO)")
                .containsEntry("chunk_index", 0)
                .containsEntry("total_chunks", 1);
    }

    @Test
    void metadataFiltersNarrowTheSearch() {
        var request = SearchRequest.builder()
                .query("password").topK(5).similarityThresholdAll()
                .filterExpression("source == 'sso.md'")
                .build();

        assertThat(vectorStore.similaritySearch(request))
                .extracting(d -> d.getMetadata().get("source"))
                .containsExactly("sso.md");
    }

    @Test
    void reingestingReplacesChunksInsteadOfDuplicatingThem() throws Exception {
        int before = everything().size();

        ingestor.ingest("classpath:kb/*.md");

        assertThat(everything()).hasSize(before);
    }

    /** Every chunk in the store: a search with no similarity threshold. */
    private List<Document> everything() {
        return vectorStore.similaritySearch(SearchRequest.builder()
                .query("anything").topK(100).similarityThresholdAll().build());
    }
}
