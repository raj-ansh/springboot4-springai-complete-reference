package com.supporthub.ai;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.supporthub.ai.reply.ReplySuggestion;
import com.supporthub.ai.reply.ReplySuggestionService;
import com.supporthub.ai.triage.TriageDecision.Category;
import com.supporthub.ai.triage.TriageService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Evaluates the real model against small golden data sets. It costs money and its
 * results vary from run to run, so it runs only on request, with
 * SUPPORTHUB_RUN_EVALUATIONS=true and a provider key in the environment: before
 * changing the model, a prompt or the provider, and on a schedule. A key that merely
 * happens to be present must not start a paid run.
 */
@SpringBootTest(properties = "spring.ai.mcp.client.enabled=false")
@EnabledIfEnvironmentVariable(named = "SUPPORTHUB_RUN_EVALUATIONS", matches = "true")
@Tag("evaluation")
class ModelEvaluationTest {

    record Case(String subject, String description, Category expected) {
    }

    @Autowired TriageService triage;
    @Autowired ReplySuggestionService replies;
    @Autowired VectorStore vectorStore;
    @Autowired ChatClient.Builder judge;

    @Test
    void triageAgreesWithTheGoldenSet() throws IOException {
        List<Case> cases = goldenSet();
        List<String> misses = new ArrayList<>();
        for (Case c : cases) {
            Category actual = triage.triage(c.subject(), c.description()).category();
            if (actual != c.expected()) {
                misses.add("%s: expected %s, got %s"
                        .formatted(c.subject(), c.expected(), actual));
            }
        }
        double accuracy = 1.0 - (double) misses.size() / cases.size();
        System.out.printf("Triage accuracy %.0f%%, misses: %s%n", accuracy * 100, misses);
        assertThat(accuracy).as("misses: %s", misses).isGreaterThanOrEqualTo(0.8);
    }

    @ParameterizedTest
    @CsvSource({
            "How long is the password reset link valid?, password-reset.md",
            "Where can I download last month's invoice?, invoices.md",
            "Which plan do we need for single sign-on?, sso.md"
    })
    void repliesAreGroundedAndRelevant(String question, String expectedSource) {
        ReplySuggestion reply = replies.suggest(question);
        assertThat(reply.sources()).contains(expectedSource);

        var context = vectorStore.similaritySearch(SearchRequest.builder()
                .query(question).topK(3).similarityThreshold(0.3).build());
        var verdict = new RelevancyEvaluator(judge)
                .evaluate(new EvaluationRequest(question, context, reply.draft()));
        assertThat(verdict.isPass()).as(reply.draft()).isTrue();
    }

    private static List<Case> goldenSet() throws IOException {
        String csv = new ClassPathResource("evaluation/triage-golden.csv")
                .getContentAsString(StandardCharsets.UTF_8);
        return csv.lines().skip(1).map(line -> {
            int first = line.indexOf(',');
            int last = line.lastIndexOf(',');   // descriptions may contain commas
            return new Case(line.substring(0, first), line.substring(first + 1, last),
                    Category.valueOf(line.substring(last + 1)));
        }).toList();
    }
}
