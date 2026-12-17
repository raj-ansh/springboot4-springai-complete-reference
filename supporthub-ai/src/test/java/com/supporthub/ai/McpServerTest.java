package com.supporthub.ai;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts SupportHub AI on a random port and talks to it with the official MCP Java
 * SDK client, exactly as an external AI assistant would.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.ai.model.chat=none",
        "spring.ai.model.embedding=none",
        "spring.ai.model.image=none",
        "spring.ai.model.audio.speech=none",
        "spring.ai.model.audio.transcription=none",
        "spring.ai.model.moderation=none",
        "spring.ai.mcp.client.enabled=false"
})
@Import(AiTestConfig.class)
class McpServerTest {

    @LocalServerPort
    int port;

    @Test
    void externalClientsCanDiscoverAndCallTools() {
        var transport = HttpClientStreamableHttpTransport
                .builder("http://localhost:" + port)
                .build();
        try (McpSyncClient client = McpClient.sync(transport).build()) {
            McpSchema.InitializeResult server = client.initialize();
            assertThat(server.serverInfo().name()).isEqualTo("supporthub");

            Tool search = client.listTools().tools().stream()
                    .filter(tool -> tool.name().equals("search_knowledge_base"))
                    .findFirst().orElseThrow();
            assertThat(search.inputSchema()).containsEntry("required", List.of("query"));
            assertThat(search.annotations().readOnlyHint()).isTrue();
            assertThat(search.annotations().destructiveHint()).isFalse();

            var request = CallToolRequest.builder("search_knowledge_base")
                    .arguments(Map.of("query", "download invoice PDF"))
                    .build();
            CallToolResult result = client.callTool(request);

            assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
            assertThat(result.content()).first()
                    .isInstanceOfSatisfying(McpSchema.TextContent.class,
                            text -> assertThat(text.text()).contains("Billing"));
        }
    }
}
