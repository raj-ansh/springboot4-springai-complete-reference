package com.supporthub.ai.kb;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

/**
 * The ETL ("extract, transform, load") side of RAG:
 * read Markdown articles, split them into chunks, embed them and store the vectors.
 */
@Component
public class KnowledgeBaseIngestor {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseIngestor.class);

    private final VectorStore vectorStore;
    private final boolean ingestOnStartup;

    public KnowledgeBaseIngestor(VectorStore vectorStore,
            @Value("${supporthub.ai.ingest-on-startup:true}") boolean ingestOnStartup) {
        this.vectorStore = vectorStore;
        this.ingestOnStartup = ingestOnStartup;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() throws IOException {
        if (ingestOnStartup) {
            int chunks = ingest("classpath:kb/*.md");
            log.info("Knowledge base ingested: {} chunks", chunks);
        }
    }

    public int ingest(String locationPattern) throws IOException {
        Resource[] files = new PathMatchingResourcePatternResolver()
                .getResources(locationPattern);
        int chunks = 0;
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(300)
                .withMinChunkSizeChars(100)
                .build();
        for (Resource file : files) {
            String source = file.getFilename();
            MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()
                    .withAdditionalMetadata("source", source)
                    .build();
            List<Document> documents =
                    new MarkdownDocumentReader(file, config).get();   // extract
            List<Document> pieces = splitter.apply(documents);        // transform
            // Replace, do not append: chunks get new random ids on every run.
            vectorStore.delete(new FilterExpressionBuilder().eq("source", source).build());
            vectorStore.add(pieces);                                  // load
            chunks += pieces.size();
        }
        return chunks;
    }
}
