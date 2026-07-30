package com.example.dish.memory.ingestion;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.control.memory.model.MemoryWriteRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

class KnowledgeChunkerTest {

    private final KnowledgeChunker chunker = new KnowledgeChunker();

    @Test
    void shouldSplitPolicyByClauseAndEnrichMetadata() {
        MemoryWriteRequest request = request("policy-refund.md", "【退款规则】\n\n一、退菜规则\n1. 上桌前可退款\n\n二、退款规则\n1. 三个工作日内到账");

        List<MemoryWriteRequest> chunks = chunker.chunk(request);

        Assertions.assertEquals(2, chunks.size());
        Assertions.assertTrue(chunks.get(0).content().contains("一、退菜规则"));
        Assertions.assertTrue(chunks.get(1).content().contains("二、退款规则"));
        Assertions.assertEquals("policy", chunks.get(0).metadata().get("documentType"));
        Assertions.assertEquals(0, chunks.get(0).metadata().get("chunkIndex"));
        Assertions.assertEquals(2, chunks.get(0).metadata().get("chunkCount"));
    }

    @Test
    void shouldKeepMenuDishBoundaryAndExtractDishMetadata() {
        MemoryWriteRequest request = request("dish-gongbao.md", "【宫保鸡丁】\n\n分类：川菜\n辣度：2级（微辣）\n价格：38元\n\n成分：\n- 主料：鸡肉、花生");

        MemoryWriteRequest chunk = chunker.chunk(request).get(0);

        Assertions.assertEquals("menu", chunk.metadata().get("documentType"));
        Assertions.assertEquals("川菜", chunk.metadata().get("cuisine"));
        Assertions.assertEquals("2级（微辣）", chunk.metadata().get("spiciness"));
        Assertions.assertEquals("38元", chunk.metadata().get("priceRange"));
        Assertions.assertEquals("鸡肉、花生", chunk.metadata().get("ingredients"));
    }

    @Test
    void shouldKeepEachFaqQuestionAndAnswerTogether() {
        MemoryWriteRequest request = request("faq.md", "Q：可以退款吗？\nA：请按退款规则办理。\n\nQ：多久到账？\nA：三个工作日内到账。");

        List<MemoryWriteRequest> chunks = chunker.chunk(request);

        Assertions.assertEquals(2, chunks.size());
        Assertions.assertTrue(chunks.get(0).content().contains("可以退款吗"));
        Assertions.assertTrue(chunks.get(0).content().contains("退款规则"));
        Assertions.assertEquals("faq", chunks.get(0).metadata().get("documentType"));
    }

    @Test
    void shouldNormalizeUnknownExplicitDocumentTypeToGeneric() {
        MemoryWriteRequest request = new MemoryWriteRequest(
                "GLOBAL", "KNOWLEDGE", MemoryLayer.LONG_TERM_KNOWLEDGE, "knowledge",
                "未分类知识", Map.of("documentType", "manual"), "trace-1");

        MemoryWriteRequest chunk = chunker.chunk(request).get(0);

        Assertions.assertEquals("generic", chunk.metadata().get("documentType"));
    }

    private MemoryWriteRequest request(String sourceFile, String content) {
        return new MemoryWriteRequest(
                "GLOBAL",
                "KNOWLEDGE",
                MemoryLayer.LONG_TERM_KNOWLEDGE,
                "knowledge",
                content,
                Map.of("sourceFile", sourceFile),
                "trace-1"
        );
    }
}
