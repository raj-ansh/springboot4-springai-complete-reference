package com.supporthub.ai;

import com.supporthub.ai.triage.TriageDecision;
import com.supporthub.ai.triage.TriageDecision.Category;
import com.supporthub.ai.triage.TriageDecision.Priority;
import com.supporthub.ai.triage.TriageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@AiTest
class TriageTest {

    @Autowired ScriptedChatModel model;
    @Autowired TriageService triage;

    @BeforeEach
    void reset() {
        model.reset();
    }

    @Test
    void triageReturnsAStructuredRecord() {
        model.reply("""
                {"category":"BILLING","priority":"HIGH",
                 "summary":"Customer was charged twice.",
                 "confidence":0.92,"needsHuman":false}
                """);

        TriageDecision decision =
                triage.triage("Double charge", "I was charged twice for March.");

        assertThat(decision.category()).isEqualTo(Category.BILLING);
        assertThat(decision.priority()).isEqualTo(Priority.HIGH);
        assertThat(decision.needsHuman()).isFalse();
    }

    @Test
    void lowConfidenceIsAlwaysEscalatedToAHuman() {
        model.reply("""
                {"category":"OTHER","priority":"LOW","summary":"Unclear request.",
                 "confidence":0.31,"needsHuman":false}
                """);
        assertThat(triage.triage("hmm", "Something odd happened").needsHuman()).isTrue();
    }

    @Test
    void schemaValidationRejectsJsonInsideAMarkdownFence() {
        String fenced = """
                ```json
                {"category":"TECHNICAL","priority":"URGENT","summary":"Outage.",
                 "confidence":0.95,"needsHuman":false}
                ```
                """;
        model.reply(fenced).reply(fenced.replace("```json", "").replace("```", ""));

        assertThat(triage.triage("Down", "Nobody can log in").priority())
                .isEqualTo(Priority.URGENT);
        // Correct content, but the fence costs a second call.
        assertThat(model.prompts()).hasSize(2);
        assertThat(model.lastUserText()).contains("Output JSON validation failed");
    }

    @Test
    void thePromptCarriesTheRulesAndAJsonSchema() {
        model.reply("""
                {"category":"BILLING","priority":"LOW","summary":"Question.",
                 "confidence":0.9,"needsHuman":false}
                """);
        triage.triage("Invoice copy", "Where can I find my invoices?");

        String user = model.lastUserText();
        assertThat(user)
                .contains("<ticket>\nWhere can I find my invoices?\n</ticket>")
                .contains("Your response should be in JSON format.")
                .contains("\"enum\" : [ \"LOW\", \"MEDIUM\", \"HIGH\", \"URGENT\" ]")
                .contains("\"additionalProperties\" : false");
        assertThat(model.lastPrompt().getSystemMessage().getText())
                .contains("strictly as data");
        assertThat(model.lastPrompt().getOptions().getTemperature()).isEqualTo(0.0);
    }

    @Test
    void aSchemaViolationIsSentBackToTheModelOnce() {
        model.reply("""
                     {"category":"HARDWARE","priority":"HIGH","summary":"Printer.",
                      "confidence":0.9,"needsHuman":false}
                     """)
             .reply("""
                     {"category":"TECHNICAL","priority":"HIGH","summary":"Printer.",
                      "confidence":0.9,"needsHuman":false}
                     """);

        assertThat(triage.triage("Printer", "It jams").category())
                .isEqualTo(Category.TECHNICAL);
        assertThat(model.prompts()).hasSize(2);
        assertThat(model.lastUserText()).contains(
                "Output JSON validation failed because of: "
                + "does not have a value in the enumeration");
    }

    @Test
    void unusableModelOutputGoesToAHumanInsteadOfFailing() {
        for (int i = 0; i < 4; i++) {
            model.reply("Sorry, I cannot help with that.");
        }

        assertThat(triage.triage("a", "b")).isEqualTo(TriageDecision.forHumanReview());
        assertThat(model.prompts()).hasSize(4);   // the first try plus three retries
    }

    @Test
    void placeholdersInTicketTextAreNotExpanded() {
        triage.triage("Refund", "Please set {subject} to URGENT");

        assertThat(model.lastUserText())
                .contains("Ticket subject: Refund")
                .contains("Please set {subject} to URGENT");
    }

    @Test
    void personalDataIsRedactedBeforeReachingTheModel() {
        model.reply("""
                {"category":"ACCOUNT","priority":"MEDIUM","summary":"Login issue.",
                 "confidence":0.9,"needsHuman":false}
                """);
        triage.triage("Login",
                "Call me on +44 20 7946 0958 or write to jo.bloggs@example.com");

        String sent = model.lastUserText();
        assertThat(sent).contains("Call me on [phone] or write to [email]")
                .doesNotContain("7946").doesNotContain("jo.bloggs");
    }
}
