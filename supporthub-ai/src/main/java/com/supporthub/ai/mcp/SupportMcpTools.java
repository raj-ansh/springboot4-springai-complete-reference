package com.supporthub.ai.mcp;

import org.springframework.ai.document.Document;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Tools published over the Model Context Protocol (MCP). Any MCP-capable assistant
 * (an IDE agent, a desktop chat app, another Spring AI application) can discover and
 * call them at {@code /mcp}. Here we publish a read-only knowledge-base search, and
 * say so in the tool annotations: by default a tool is described as destructive.
 */
@Component
public class SupportMcpTools {

    private final VectorStore vectorStore;

    public SupportMcpTools(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @McpTool(name = "search_knowledge_base",
             title = "Search the knowledge base",
             description = "Search SupportHub's public help articles "
                     + "and return the most relevant passages",
             annotations = @McpTool.McpAnnotations(
                     readOnlyHint = true, destructiveHint = false,
                     idempotentHint = true, openWorldHint = false))
    public List<String> searchKnowledgeBase(
            @McpToolParam(description = "What the user wants to know", required = true)
            String query) {
        var request = SearchRequest.builder().query(query).topK(2).build();
        return vectorStore.similaritySearch(request)
                .stream()
                .map(Document::getText)
                .toList();
    }
}
