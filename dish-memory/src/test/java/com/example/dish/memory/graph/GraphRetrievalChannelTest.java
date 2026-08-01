package com.example.dish.memory.graph;

import com.example.dish.memory.retrieval.RetrievalQuery;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class GraphRetrievalChannelTest {
    @Test
    void shouldProduceExplainableTenantScopedCandidate() {
        InMemoryGraphStore store = new InMemoryGraphStore();
        store.save(new GraphStorePort.Node("STORE_A","A","DISH","宫保鸡丁", Map.of(),1,"TRACE",java.time.Instant.EPOCH));
        store.save(new GraphStorePort.Node("STORE_A","B","INGREDIENT","花生",Map.of(),1,"TRACE",java.time.Instant.EPOCH));
        store.save(new GraphStorePort.Edge("STORE_A","E","A","B","CONTAINS",Map.of(),1,"TRACE",java.time.Instant.EPOCH));

        var result = new GraphRetrievalChannel(store).retrieve(new RetrievalQuery("STORE_A","宫保鸡丁有哪些原料",10));

        assertEquals(1,result.size());
        assertEquals("knowledge-graph",result.get(0).retrievalSource());
        assertEquals("CONTAINS",result.get(0).entry().metadata().get("relation"));
        assertTrue(new GraphRetrievalChannel(store).retrieve(new RetrievalQuery("STORE_B","宫保鸡丁",10)).isEmpty());
    }
}
