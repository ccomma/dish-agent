package com.example.dish.memory.knowledge.elasticsearch;

import com.example.dish.memory.storage.EmbeddingModelFactory;
import dev.langchain4j.model.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Elasticsearch 长期知识 provider 装配入口。
 */
@Configuration
@ConditionalOnProperty(name = "memory.long-term.search-provider", havingValue = "elasticsearch")
public class ElasticsearchKnowledgeConfiguration {

    @Bean
    ElasticsearchTransport elasticsearchTransport(
            RestClient.Builder builder,
            @Value("${memory.long-term.elasticsearch.base-url:http://localhost:9200}") String baseUrl,
            @Value("${memory.long-term.elasticsearch.connect-timeout:2s}") Duration connectTimeout,
            @Value("${memory.long-term.elasticsearch.read-timeout:3s}") Duration readTimeout,
            @Value("${memory.long-term.elasticsearch.ca-certificate:}") String caCertificate,
            @Value("${memory.long-term.elasticsearch.api-key:}") String apiKey,
            @Value("${memory.long-term.elasticsearch.username:}") String username,
            @Value("${memory.long-term.elasticsearch.password:}") String password) {
        ElasticsearchConnectionSettings settings = new ElasticsearchConnectionSettings(
                baseUrl, connectTimeout, readTimeout, caCertificate);
        return new RestElasticsearchTransport(builder, settings, apiKey, username, password);
    }

    @Bean
    ElasticsearchIndexContract elasticsearchIndexContract(
            @Value("${memory.long-term.elasticsearch.template-name:dish-memory-long-term-template-v1}") String templateName,
            @Value("${memory.long-term.elasticsearch.index-pattern:dish-memory-long-term-v001-*}") String indexPattern,
            @Value("${memory.long-term.elasticsearch.physical-index:dish-memory-long-term-v001-000001}") String physicalIndex,
            @Value("${memory.long-term.elasticsearch.read-alias:dish-memory-long-term-read}") String readAlias,
            @Value("${memory.long-term.elasticsearch.write-alias:dish-memory-long-term-write}") String writeAlias,
            @Value("${memory.long-term.elasticsearch.schema-version:1}") int schemaVersion,
            @Value("${memory.long-term.elasticsearch.embedding-model:hash-embedding}") String embeddingModel,
            @Value("${memory.retrieval.vector-dim:128}") int embeddingDimension,
            @Value("${memory.long-term.elasticsearch.analyzer:standard}") String analyzer) {
        return new ElasticsearchIndexContract(templateName, indexPattern, physicalIndex,
                readAlias, writeAlias, schemaVersion, embeddingModel, embeddingDimension, analyzer);
    }

    @Bean(initMethod = "initialize")
    ElasticsearchIndexBootstrap elasticsearchIndexBootstrap(
            ElasticsearchTransport transport,
            ElasticsearchIndexContract contract,
            @Value("${memory.long-term.elasticsearch.bootstrap-mode:validate}") String bootstrapMode) {
        return new ElasticsearchIndexBootstrap(
                transport, contract, ElasticsearchBootstrapMode.from(bootstrapMode));
    }

    @Bean
    ElasticsearchHybridKnowledgeAdapter elasticsearchHybridKnowledgeAdapter(
            ElasticsearchTransport transport,
            @Value("${memory.retrieval.vector-dim:128}") int vectorDim,
            @Value("${memory.long-term.embedding-provider:hash}") String embeddingProvider,
            @Value("${memory.long-term.openai.api-key:}") String openAiApiKey,
            @Value("${memory.long-term.openai.base-url:https://api.openai.com/v1}") String openAiBaseUrl,
            @Value("${memory.long-term.openai.model:text-embedding-3-small}") String openAiModel,
            ElasticsearchIndexContract indexContract,
            @Value("${memory.long-term.elasticsearch.k:20}") int vectorK,
            @Value("${memory.long-term.elasticsearch.num-candidates:100}") int numCandidates,
            @Value("${memory.long-term.elasticsearch.lexical-boost:0.4}") double lexicalBoost,
            @Value("${memory.long-term.elasticsearch.vector-boost:0.6}") double vectorBoost) {
        EmbeddingModel embeddingModel = new EmbeddingModelFactory().create(
                embeddingProvider, openAiApiKey, openAiBaseUrl, openAiModel, vectorDim);
        return new ElasticsearchHybridKnowledgeAdapter(
                transport, embeddingModel, indexContract, vectorK, numCandidates, lexicalBoost, vectorBoost);
    }
}
