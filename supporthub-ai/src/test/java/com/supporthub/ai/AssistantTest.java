package com.supporthub.ai;

import java.util.List;

import com.supporthub.ai.chat.SupportChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@AiTest
class AssistantTest {

    static final String CARLA = "carla@customer.example";

    @Autowired ScriptedChatModel model;
    @Autowired SupportChatService chat;
    @Autowired SessionService sessions;

    @BeforeEach
    void reset() {
        model.reset();
    }

    @Test
    void toolsAreAdvertisedWithAJsonSchema() {
        chat.chat("conv-schema", CARLA, "Hi");

        var options = (ToolCallingChatOptions) model.lastPrompt().getOptions();
        var tools = options.getToolCallbacks().stream()
                .map(callback -> callback.getToolDefinition())
                .toList();
        assertThat(tools).extracting(ToolDefinition::name)
                .containsExactlyInAnyOrder("ticketStatus", "openTicket");
        assertThat(tools).filteredOn(t -> t.name().equals("ticketStatus"))
                .singleElement()
                .extracting(ToolDefinition::inputSchema).asString()
                .containsIgnoringWhitespaces("\"ticketId\" : { \"type\" : \"integer\"");
    }

    @Test
    void theModelCanCallToolsAndToolsEnforceOwnership() {
        model.requestTool("ticketStatus", "{\"ticketId\": 42}")
             .reply(prompt -> new AssistantMessage(
                     "Here is what I found: " + lastToolResult(prompt.getInstructions())));

        String reply = chat.chat("conv-tools", CARLA, "What's happening with ticket 42?");
        // A String returned by a @Tool method reaches the model JSON-encoded.
        assertThat(reply).contains("Ticket 42").contains("Invoice missing")
                .contains("is IN_PROGRESS");

        model.requestTool("ticketStatus", "{\"ticketId\": 43}")
             .reply(prompt -> new AssistantMessage(lastToolResult(prompt.getInstructions())));

        String denied = chat.chat("conv-tools-2", CARLA, "And ticket 43?");
        assertThat(denied).contains("No ticket 43 was found for this customer");
    }

    @Test
    void chatMemoryCarriesEarlierTurnsIntoLaterPrompts() {
        model.reply("Nice to meet you, Carla.").reply("You told me your name is Carla.");

        chat.chat("conv-memory", CARLA, "Hi, my name is Carla.");
        chat.chat("conv-memory", CARLA, "What is my name?");

        assertThat(history()).containsExactly(
                "Hi, my name is Carla.", "Nice to meet you, Carla.", "What is my name?");
    }

    @Test
    void conversationsAreKeptApart() {
        chat.chat("conv-a", CARLA, "My order number is 7781.");
        chat.chat("conv-b", CARLA, "What is my order number?");

        assertThat(history()).containsExactly("What is my order number?");
    }

    @Test
    void memoryKeepsOnlyTheLastTwentyMessages() {
        for (int turn = 1; turn <= 12; turn++) {
            model.reply("Answer " + turn);
            chat.chat("conv-window", CARLA, "Question " + turn);
        }

        List<String> history = history();
        // the last 20 stored events, plus the new question
        assertThat(history).hasSize(21)
                .startsWith("Question 2", "Answer 2")
                .endsWith("Answer 11", "Question 12")
                .doesNotContain("Question 1", "Answer 1");
        // the session itself keeps the whole conversation
        assertThat(sessions.getEvents("conv-window")).hasSize(24);
    }

    @Test
    void personalDataNeverEntersTheChatMemory() {
        chat.chat("conv-pii", CARLA, "Please call me back on 0161 496 0000.");

        assertThat(sessions.getMessages("conv-pii")).first()
                .extracting(Message::getText)
                .isEqualTo("Please call me back on [phone].");
    }

    @Test
    void streamingDeliversTheReplyInPieces() {
        model.reply("Your ticket is being handled. ");
        var pieces = chat.stream("conv-stream", CARLA, "Status?").collectList().block();
        assertThat(pieces).hasSizeGreaterThan(1);
        assertThat(String.join("", pieces)).isEqualTo("Your ticket is being handled. ");
    }

    /** The texts of the last prompt, without the system message. */
    private List<String> history() {
        return model.lastPrompt().getInstructions().stream()
                .filter(m -> m.getMessageType() != MessageType.SYSTEM)
                .map(Message::getText)
                .toList();
    }

    private static String lastToolResult(List<Message> messages) {
        return messages.stream()
                .filter(ToolResponseMessage.class::isInstance)
                .map(ToolResponseMessage.class::cast)
                .reduce((a, b) -> b)
                .map(m -> m.getResponses().getFirst().responseData())
                .orElse("(no tool result)");
    }
}
