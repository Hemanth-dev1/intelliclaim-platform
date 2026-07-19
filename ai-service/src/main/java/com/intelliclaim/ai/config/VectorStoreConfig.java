package com.intelliclaim.ai.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * Configures the pgvector-backed {@link VectorStore} used for RAG.
 * <p>
 * Spring AI auto-configuration creates the schema (vector extension + table)
 * when {@code spring.ai.vectorstore.pgvector.initialize-schema=true}.
 * This bean wraps the auto-configured {@link PgVectorStore} for use by
 * the chatbot service.
 */
@Configuration
public class VectorStoreConfig {

    private final DataSource dataSource;
    private final EmbeddingModel embeddingModel;

    public VectorStoreConfig(DataSource dataSource, EmbeddingModel embeddingModel) {
        this.dataSource = dataSource;
        this.embeddingModel = embeddingModel;
    }

    @Bean
    public VectorStore vectorStore(JdbcTemplate jdbcTemplate) {
        return PgVectorStore.builder(jdbcTemplate, embeddingModel)
                .dimensions(384)               // matches all-MiniLM-L6-v2
                .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
                .indexType(PgVectorStore.PgIndexType.HNSW)
                .initializeSchema(true)
                .build();
    }
}
