package com.supporthub.ai;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import reactor.core.publisher.Flux;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * A deterministic stand-in for a real LLM. Tests script the replies (including tool-call
 * requests) and inspect every prompt the application sent. No network, no cost, no flakiness.
 */
public class ScriptedChatModel implements ChatModel {

    private final Deque<Function<Prompt, AssistantMessage>> script = new ArrayDeque<>();
    private final List<Prompt> prompts = new CopyOnWriteArrayList<>();

    public ScriptedChatModel reply(String text) {
        script.add(p -> new AssistantMessage(text));
        return this;
    }

    public ScriptedChatModel reply(Function<Prompt, AssistantMessage> responder) {
        script.add(responder);
        return this;
    }

    /** The model asks the application to run a tool, like a real model would. */
    public ScriptedChatModel requestTool(String toolName, String jsonArguments) {
        script.add(p -> AssistantMessage.builder()
                .content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall(
                        "call-1", "function", toolName, jsonArguments)))
                .build());
        return this;
    }

    public List<Prompt> prompts() {
        return List.copyOf(prompts);
    }

    public Prompt lastPrompt() {
        return prompts.getLast();
    }

    /**
     * The text of the last prompt's user message, with line endings normalized:
     * generated parts such as JSON schemas use the platform line separator.
     */
    public String lastUserText() {
        return lastPrompt().getUserMessage().getText().replace("\r\n", "\n");
    }

    public void reset() {
        script.clear();
        prompts.clear();
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        prompts.add(prompt);
        Function<Prompt, AssistantMessage> next = script.isEmpty()
                ? p -> new AssistantMessage("OK")
                : script.poll();
        return new ChatResponse(List.of(new Generation(next.apply(prompt))));
    }

    /** Streams the scripted text word by word. */
    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        String text = call(prompt).getResult().getOutput().getText();
        return Flux.fromIterable(Arrays.asList(text.split("(?<= )")))
                   .map(word -> new ChatResponse(
                           List.of(new Generation(new AssistantMessage(word)))));
    }

    /**
     * Real providers return options that implement {@link ToolCallingChatOptions}; they carry
     * the tool definitions and switch on the tool-execution loop. A fake must do the same,
     * or tools are silently ignored. (getDefaultOptions() is deprecated for removal in
     * Spring AI 2.1; ChatClient reads getOptions().)
     */
    @Override
    public ChatOptions getOptions() {
        return ToolCallingChatOptions.builder().build();
    }
}
