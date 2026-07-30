package com.example.dish.memory.knowledge.elasticsearch;

import java.time.Duration;

/** Elasticsearch 有界连接与 TLS 信任配置。 */
public record ElasticsearchConnectionSettings(String baseUrl,
                                              Duration connectTimeout,
                                              Duration readTimeout,
                                              String caCertificate) {

    public ElasticsearchConnectionSettings {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Elasticsearch baseUrl 不能为空");
        }
        if (connectTimeout == null || connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("Elasticsearch connectTimeout 必须为正数");
        }
        if (readTimeout == null || readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("Elasticsearch readTimeout 必须为正数");
        }
        caCertificate = caCertificate == null ? "" : caCertificate.trim();
    }
}
