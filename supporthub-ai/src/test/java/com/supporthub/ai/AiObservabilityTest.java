package com.supporthub.ai;

import com.supporthub.ai.chat.SupportChatService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@AiTest
class AiObservabilityTest {

    @Autowired ScriptedChatModel model;
    @Autowired SupportChatService chat;
    @Autowired MeterRegistry meters;

    @Test
    void chatClientCallsAndAdvisorsAreTimed() {
        model.reply("Hello!");
        chat.chat("conv-metrics", "carla@customer.example", "Hi");

        Timer client = meters.get("spring.ai.chat.client")
                .tag("spring.ai.chat.client.stream", "false").timer();
        assertThat(client.count()).isPositive();

        Timer redaction = meters.get("spring.ai.advisor")
                .tag("spring.ai.advisor.name", "PiiRedactionAdvisor").timer();
        assertThat(redaction.count()).isPositive();
    }
}
