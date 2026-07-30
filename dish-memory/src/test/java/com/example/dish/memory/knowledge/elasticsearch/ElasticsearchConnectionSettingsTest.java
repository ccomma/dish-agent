package com.example.dish.memory.knowledge.elasticsearch;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Duration;

class ElasticsearchConnectionSettingsTest {

    @Test
    void shouldRequireBoundedPositiveTimeouts() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ElasticsearchConnectionSettings(
                        "https://elasticsearch:9200", Duration.ZERO, Duration.ofSeconds(3), ""));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ElasticsearchConnectionSettings(
                        "https://elasticsearch:9200", Duration.ofSeconds(2), Duration.ZERO, ""));
    }

    @Test
    void shouldKeepCaCertificateOptionalForJvmTrustStore() {
        ElasticsearchConnectionSettings settings = new ElasticsearchConnectionSettings(
                "https://elasticsearch:9200", Duration.ofSeconds(2), Duration.ofSeconds(3), "");

        Assertions.assertEquals(Duration.ofSeconds(2), settings.connectTimeout());
        Assertions.assertEquals(Duration.ofSeconds(3), settings.readTimeout());
        Assertions.assertTrue(settings.caCertificate().isEmpty());
    }
}
