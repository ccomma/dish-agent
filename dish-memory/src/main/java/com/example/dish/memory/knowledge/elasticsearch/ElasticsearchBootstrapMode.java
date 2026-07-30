package com.example.dish.memory.knowledge.elasticsearch;

import java.util.Locale;

/** Elasticsearch 索引启动治理模式。 */
public enum ElasticsearchBootstrapMode {
    VALIDATE,
    CREATE_OR_VALIDATE,
    DISABLED;

    public static ElasticsearchBootstrapMode from(String value) {
        if (value == null || value.isBlank()) {
            return VALIDATE;
        }
        try {
            return valueOf(value.trim().replace('-', '_').toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "不支持的 Elasticsearch bootstrap mode: " + value
                            + "，仅支持 validate/create-or-validate/disabled", exception);
        }
    }
}
