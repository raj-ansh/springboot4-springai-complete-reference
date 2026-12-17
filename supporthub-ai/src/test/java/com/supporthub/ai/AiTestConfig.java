package com.supporthub.ai;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/** Replaces the real model provider with deterministic fakes. */
@TestConfiguration
public class AiTestConfig {

    @Bean
    ScriptedChatModel chatModel() {
        return new ScriptedChatModel();
    }

    @Bean
    BagOfWordsEmbeddingModel embeddingModel() {
        return new BagOfWordsEmbeddingModel();
    }
}
