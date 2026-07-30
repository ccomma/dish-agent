package com.example.dish.memory.ingestion;

import com.example.dish.control.memory.model.MemoryWriteRequest;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 长期知识领域分块器。
 * 统一检索底座在写入前识别文档类型，按领域边界切分并补齐可检索元数据，
 * 业务 Agent 只需使用统一的 MemoryWriteRequest 契约。
 */
public class KnowledgeChunker {

    private static final Pattern POLICY_BOUNDARY = Pattern.compile("(?m)(?=^\\s*(?:[一二三四五六七八九十百]+、|第\\d+条))");
    private static final Pattern FAQ_BOUNDARY = Pattern.compile("(?m)(?=^\\s*(?:Q|问)\\s*[:：])");
    private static final Pattern MENU_BOUNDARY = Pattern.compile("(?m)(?=^\\s*【[^】]+】)");
    private static final Pattern RECIPE_BOUNDARY = Pattern.compile("(?m)(?=^\\s*(?:第\\d+步|步骤\\s*\\d+))");
    private static final Pattern DISH_NAME = Pattern.compile("【([^】]+)】");

    public List<MemoryWriteRequest> chunk(MemoryWriteRequest request) {
        if (request == null || StringUtils.isBlank(request.content())) {
            return List.of();
        }

        String documentType = detectDocumentType(request);
        List<String> contents = split(request.content(), documentType);
        List<MemoryWriteRequest> chunks = new ArrayList<>();
        for (int index = 0; index < contents.size(); index++) {
            Map<String, Object> metadata = enrichMetadata(request.metadata(), contents.get(index), documentType, index, contents.size());
            chunks.add(new MemoryWriteRequest(
                    request.tenantId(),
                    request.sessionId(),
                    request.memoryLayer(),
                    request.memoryType(),
                    contents.get(index),
                    Map.copyOf(metadata),
                    request.traceId()
            ));
        }
        return List.copyOf(chunks);
    }

    private String detectDocumentType(MemoryWriteRequest request) {
        Object explicitType = request.metadata() != null ? request.metadata().get("documentType") : null;
        if (explicitType != null && StringUtils.isNotBlank(explicitType.toString())) {
            String normalized = explicitType.toString().trim().toLowerCase(Locale.ROOT);
            return switch (normalized) {
                case "menu", "recipe", "policy", "faq", "generic" -> normalized;
                default -> "generic";
            };
        }
        String sourceFile = request.metadata() != null ? String.valueOf(request.metadata().getOrDefault("sourceFile", "")) : "";
        String normalizedSource = sourceFile.toLowerCase(Locale.ROOT);
        if (normalizedSource.contains("policy") || normalizedSource.contains("refund")) {
            return "policy";
        }
        if (normalizedSource.contains("faq")) {
            return "faq";
        }
        if (normalizedSource.contains("recipe") || normalizedSource.contains("cooking")) {
            return "recipe";
        }
        if (normalizedSource.contains("dish") || normalizedSource.contains("menu")) {
            return "menu";
        }
        return "generic";
    }

    private List<String> split(String content, String documentType) {
        Pattern boundary = switch (documentType) {
            case "policy" -> POLICY_BOUNDARY;
            case "faq" -> FAQ_BOUNDARY;
            case "menu" -> MENU_BOUNDARY;
            case "recipe" -> RECIPE_BOUNDARY;
            default -> null;
        };
        if (boundary == null) {
            return List.of(content.trim());
        }
        String[] parts = boundary.split(content);
        List<String> chunks = new ArrayList<>();
        for (String part : parts) {
            if (StringUtils.isNotBlank(part)) {
                chunks.add(part.trim());
            }
        }
        if ("policy".equals(documentType) && chunks.size() > 1
                && !chunks.get(0).matches("(?s).*^[一二三四五六七八九十百]+、.*")) {
            chunks.set(1, chunks.get(0) + "\n\n" + chunks.get(1));
            chunks.remove(0);
        }
        return chunks.isEmpty() ? List.of(content.trim()) : chunks;
    }

    private Map<String, Object> enrichMetadata(Map<String, Object> sourceMetadata,
                                                String content,
                                                String documentType,
                                                int chunkIndex,
                                                int chunkCount) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        if (sourceMetadata != null) {
            metadata.putAll(sourceMetadata);
        }
        metadata.put("documentType", documentType);
        metadata.put("chunkIndex", chunkIndex);
        metadata.put("chunkCount", chunkCount);

        if ("menu".equals(documentType)) {
            findDishName(content).ifPresent(value -> metadata.put("dishName", value));
            findField(content, "分类").ifPresent(value -> metadata.put("cuisine", value));
            findField(content, "辣度").ifPresent(value -> metadata.put("spiciness", value));
            findField(content, "价格").ifPresent(value -> metadata.put("priceRange", value));
            findField(content, "- 主料").ifPresent(value -> metadata.put("ingredients", value));
        }
        return metadata;
    }

    private java.util.Optional<String> findDishName(String content) {
        Matcher matcher = DISH_NAME.matcher(content);
        return matcher.find() ? java.util.Optional.of(matcher.group(1).trim()) : java.util.Optional.empty();
    }

    private java.util.Optional<String> findField(String content, String field) {
        Pattern pattern = Pattern.compile("(?m)^\\s*" + Pattern.quote(field) + "[:：]\\s*(.+)$");
        Matcher matcher = pattern.matcher(content);
        return matcher.find() ? java.util.Optional.of(matcher.group(1).trim()) : java.util.Optional.empty();
    }
}
