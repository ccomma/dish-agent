package com.example.dish.memory.knowledge.elasticsearch;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.http.HttpClient;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.util.Base64;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 基于 Spring RestClient 的 Elasticsearch HTTP 传输实现。
 */
public class RestElasticsearchTransport implements ElasticsearchTransport {

    private final RestClient client;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RestElasticsearchTransport(RestClient.Builder builder,
                                      String baseUrl,
                                      String apiKey,
                                      String username,
                                      String password) {
        this(builder, new ElasticsearchConnectionSettings(
                baseUrl, java.time.Duration.ofSeconds(2), java.time.Duration.ofSeconds(3), ""),
                apiKey, username, password);
    }

    public RestElasticsearchTransport(RestClient.Builder builder,
                                      ElasticsearchConnectionSettings settings,
                                      String apiKey,
                                      String username,
                                      String password) {
        HttpClient.Builder httpClient = HttpClient.newBuilder()
                .connectTimeout(settings.connectTimeout());
        if (!settings.caCertificate().isBlank()) {
            httpClient.sslContext(sslContext(settings.caCertificate()));
        }
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient.build());
        requestFactory.setReadTimeout(settings.readTimeout());
        RestClient.Builder configured = builder.baseUrl(settings.baseUrl()).requestFactory(requestFactory);
        if (apiKey != null && !apiKey.isBlank()) {
            configured.defaultHeader(HttpHeaders.AUTHORIZATION, "ApiKey " + apiKey);
        } else if (username != null && !username.isBlank()) {
            String credentials = Base64.getEncoder().encodeToString(
                    (username + ":" + (password == null ? "" : password)).getBytes(StandardCharsets.UTF_8));
            configured.defaultHeader(HttpHeaders.AUTHORIZATION, "Basic " + credentials);
        }
        this.client = configured.build();
    }

    @Override
    public boolean indexTemplateExists(String templateName) {
        return exists("/_index_template/{name}", templateName);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> indexTemplate(String templateName) {
        Map<String, Object> response = client.get().uri("/_index_template/{name}", templateName)
                .retrieve().body(Map.class);
        if (response == null || !(response.get("index_templates") instanceof List<?> templates)
                || templates.isEmpty() || !(templates.get(0) instanceof Map<?, ?> entry)
                || !(entry.get("index_template") instanceof Map<?, ?> template)) {
            return Map.of();
        }
        return (Map<String, Object>) template;
    }

    @Override
    public void putIndexTemplate(String templateName, Map<String, Object> template) {
        client.put().uri("/_index_template/{name}", templateName)
                .body(template).retrieve().toBodilessEntity();
    }

    @Override
    public boolean indexExists(String index) {
        return exists("/{index}", index);
    }

    @Override
    public void createIndex(String index, Map<String, Object> body) {
        client.put().uri("/{index}", index).body(body).retrieve().toBodilessEntity();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> mapping(String indexOrAlias) {
        Map<String, Object> response = client.get().uri("/{index}/_mapping", indexOrAlias)
                .retrieve().body(Map.class);
        return response == null ? Map.of() : response;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> alias(String alias) {
        try {
            Map<String, Object> response = client.get().uri("/_alias/{alias}", alias)
                    .retrieve().body(Map.class);
            return response == null ? Map.of() : response;
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                return Map.of();
            }
            throw exception;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public void bulk(String writeAlias, List<ElasticsearchBulkOperation> operations) {
        if (operations == null || operations.isEmpty()) {
            return;
        }
        List<ElasticsearchBulkOperation> pending = List.copyOf(operations);
        for (int attempt = 0; attempt < 3; attempt++) {
            Map<String, Object> response;
            try {
                response = executeBulk(writeAlias, ndjson(pending));
            } catch (RestClientResponseException exception) {
                if (!retryable(exception.getStatusCode().value()) || attempt == 2) {
                    throw exception;
                }
                backoff(attempt);
                continue;
            }
            List<ElasticsearchBulkResponse.Failure> failures = ElasticsearchBulkResponse.failures(response);
            if (failures.isEmpty()) {
                return;
            }
            if (attempt == 2 || failures.stream().anyMatch(failure -> !failure.retryable())) {
                ElasticsearchBulkResponse.validate(response);
            }
            Set<String> retryIds = failures.stream()
                    .map(ElasticsearchBulkResponse.Failure::id)
                    .collect(Collectors.toSet());
            pending = pending.stream().filter(operation -> retryIds.contains(operation.id())).toList();
            backoff(attempt);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> search(String index, Map<String, Object> body) {
        Map<String, Object> response = client.post().uri("/{index}/_search", index)
                .body(body).retrieve().body(Map.class);
        return response == null ? Map.of() : response;
    }

    private boolean exists(String uriTemplate, String name) {
        try {
            client.head().uri(uriTemplate, name).retrieve().toBodilessEntity();
            return true;
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                return false;
            }
            throw exception;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> executeBulk(String writeAlias, String body) {
        Map<String, Object> response = client.post().uri("/{alias}/_bulk", writeAlias)
                .contentType(MediaType.parseMediaType("application/x-ndjson"))
                .body(body).retrieve().body(Map.class);
        return response == null ? Map.of() : response;
    }

    private String ndjson(List<ElasticsearchBulkOperation> operations) {
        StringBuilder body = new StringBuilder();
        try {
            for (ElasticsearchBulkOperation operation : operations) {
                body.append(objectMapper.writeValueAsString(
                        Map.of("index", Map.of("_id", operation.id())))).append('\n');
                body.append(objectMapper.writeValueAsString(operation.source())).append('\n');
            }
            return body.toString();
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("无法序列化 Elasticsearch bulk 请求", exception);
        }
    }

    private boolean retryable(int status) {
        return status == 429 || status == 502 || status == 503;
    }

    private void backoff(int attempt) {
        try {
            Thread.sleep(100L << attempt);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Elasticsearch bulk 重试被中断", exception);
        }
    }

    private SSLContext sslContext(String caCertificate) {
        try (java.io.InputStream input = Files.newInputStream(Path.of(caCertificate))) {
            Certificate certificate = CertificateFactory.getInstance("X.509").generateCertificate(input);
            KeyStore trustStore = KeyStore.getInstance(KeyStore.getDefaultType());
            trustStore.load(null, null);
            trustStore.setCertificateEntry("elasticsearch-ca", certificate);
            TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(
                    TrustManagerFactory.getDefaultAlgorithm());
            trustManagerFactory.init(trustStore);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, trustManagerFactory.getTrustManagers(), null);
            return context;
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "无法加载 Elasticsearch CA 证书: " + caCertificate, exception);
        }
    }
}
