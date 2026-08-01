package com.example.dish.memory.graph;

import com.example.dish.control.memory.model.MemoryLayer;
import com.example.dish.memory.model.MemoryEntry;
import com.example.dish.memory.retrieval.RetrievalChannel;
import com.example.dish.memory.retrieval.RetrievalQuery;
import com.example.dish.memory.retrieval.ScoredDocument;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 图谱召回通道，仅生成候选，最终融合与排序继续交给 Phase 6 流水线。 */
@Component
public class GraphRetrievalChannel implements RetrievalChannel {
    private final GraphStorePort store;
    public GraphRetrievalChannel(GraphStorePort store) { this.store = store; }

    @Override
    public List<ScoredDocument> retrieve(RetrievalQuery query) {
        List<ScoredDocument> result = new ArrayList<>();
        for (GraphStorePort.Node start : store.searchNodes(query.tenantId(), query.query(), 5)) {
            for (GraphStorePort.Edge edge : store.outgoing(query.tenantId(), start.id())) {
                GraphStorePort.Node target = store.node(query.tenantId(), edge.to());
                if (target == null) continue;
                String content = start.name() + " " + edge.relation() + " " + target.name();
                MemoryEntry entry = new MemoryEntry("graph:" + edge.id(), MemoryLayer.LONG_TERM_KNOWLEDGE,
                        "knowledge_graph_path", content,
                        Map.of("startNodeId", start.id(), "targetNodeId", target.id(), "relation", edge.relation()),
                        null, Instant.EPOCH, 0, "knowledge-graph");
                result.add(new ScoredDocument(entry, 1.0, "knowledge-graph"));
                if (result.size() >= query.limit()) return List.copyOf(result);
            }
        }
        return List.copyOf(result);
    }
}
