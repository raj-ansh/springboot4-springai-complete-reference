package com.supporthub.ai;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

@AiTest
@AutoConfigureMockMvc
class AiEndpointsTest {

    @Autowired ScriptedChatModel model;
    @Autowired MockMvcTester mvc;

    @Test
    void invalidRequestsNeverReachTheModel() {
        model.reset();
        assertThat(mvc.post().uri("/api/ai/triage")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"subject\":\"\",\"description\":\"x\"}"))
                .hasStatus(400)
                .bodyJson().extractingPath("$.title").isEqualTo("Bad Request");
        assertThat(model.prompts()).isEmpty();
    }

    @Test
    void triageOverHttpReturnsTheRecordAsJson() {
        model.reply("""
                {"category":"BILLING","priority":"HIGH",
                 "summary":"Customer was charged twice.",
                 "confidence":0.92,"needsHuman":false}
                """);
        assertThat(mvc.post().uri("/api/ai/triage")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"subject":"Double charge",
                         "description":"I was charged twice for March."}
                        """))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {"category":"BILLING","priority":"HIGH","needsHuman":false}
                        """);
    }

    @Test
    void theAssistantStreamsServerSentEvents() {
        model.reply("Your ticket is being handled.");
        var result = mvc.post().uri("/api/ai/chat/conv-sse/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"customerEmail":"carla@customer.example","message":"Status?"}
                        """)
                .exchange();

        assertThat(result).hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM);
        assertThat(result).bodyText()
                .isEqualTo("data: Your \n\ndata: ticket \n\ndata: is \n\n"
                        + "data: being \n\ndata: handled.\n\n");
    }
}
