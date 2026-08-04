package com.example.dish.memory.graph;

import com.example.dish.control.graph.model.*;
import com.example.dish.control.graph.service.KnowledgeGraphService;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

/** 知识图谱服务门面，负责租户边界、写入校验、版本和有界遍历。 */
@Service
@DubboService(interfaceClass = KnowledgeGraphService.class, timeout = 5000, retries = 0)
public class KnowledgeGraphServiceImpl implements KnowledgeGraphService {
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9._:-]{1,128}");
    private final GraphStorePort store;

    public KnowledgeGraphServiceImpl(GraphStorePort store) { this.store = store; }

    public synchronized GraphWriteResult upsertNode(KnowledgeNodeUpsertRequest request) {
        if (request == null || !validTokens(request.tenantId(), request.nodeId(), request.nodeType(), request.traceId())
                || invalidText(request.name(), 200) || !validAttributes(request.attributes())) return invalid();
        GraphStorePort.Node current = store.node(request.tenantId(), request.nodeId());
        long version = current == null ? 0 : current.version();
        if (version != request.expectedVersion()) return conflict(version);
        store.save(new GraphStorePort.Node(request.tenantId(), request.nodeId(), request.nodeType(), request.name(),
                Map.copyOf(request.attributes()), version + 1, request.traceId(), Instant.now()));
        return ok(version + 1);
    }

    public synchronized GraphWriteResult upsertEdge(KnowledgeEdgeUpsertRequest request) {
        if (request == null || !validTokens(request.tenantId(), request.edgeId(), request.fromNodeId(), request.toNodeId(), request.relation(), request.traceId())
                || !validAttributes(request.attributes()) || store.node(request.tenantId(), request.fromNodeId()) == null
                || store.node(request.tenantId(), request.toNodeId()) == null) return invalid();
        GraphStorePort.Edge current = store.edge(request.tenantId(), request.edgeId());
        long version = current == null ? 0 : current.version();
        if (version != request.expectedVersion()) return conflict(version);
        store.save(new GraphStorePort.Edge(request.tenantId(), request.edgeId(), request.fromNodeId(), request.toNodeId(),
                request.relation(), Map.copyOf(request.attributes()), version + 1, request.traceId(), Instant.now()));
        return ok(version + 1);
    }

    public synchronized GraphWriteResult upsertAsset(KnowledgeAssetUpsertRequest request) {
        if (request == null || !validTokens(request.tenantId(), request.assetId(), request.nodeId(), request.traceId())
                || store.node(request.tenantId(), request.nodeId()) == null || !validAsset(request)) return invalid();
        GraphStorePort.Asset current = store.asset(request.tenantId(), request.assetId());
        long version = current == null ? 0 : current.version();
        if (version != request.expectedVersion()) return conflict(version);
        store.save(new GraphStorePort.Asset(request.tenantId(), request.assetId(), request.nodeId(), request.uri(),
                request.mimeType(), request.altText(), request.checksum(), version + 1, request.traceId(), Instant.now()));
        return ok(version + 1);
    }

    public GraphWriteResult delete(GraphDeleteRequest request) {
        if (request == null || !validTokens(request.tenantId(), request.entityType(), request.entityId(), request.traceId())
                || !Set.of("NODE", "EDGE", "ASSET").contains(request.entityType())) return invalid();
        store.delete(request.tenantId(), request.entityType(), request.entityId());
        return ok(0);
    }

    public GraphPathResult findPaths(GraphPathQuery query) {
        if (query == null || !validTokens(query.tenantId(), query.startNodeId()) || query.maxHops() < 1
                || query.maxHops() > 3 || query.limit() < 1 || query.limit() > 50) return invalidPaths();
        if (store.node(query.tenantId(), query.startNodeId()) == null) return new GraphPathResult(true, "OK", "", List.of());
        List<GraphPath> paths = new ArrayList<>();
        Deque<PathState> queue = new ArrayDeque<>();
        queue.add(new PathState(query.startNodeId(), List.of(query.startNodeId()), List.of(), List.of(), Set.of(query.startNodeId())));
        while (!queue.isEmpty() && paths.size() < query.limit()) expand(query, queue.remove(), queue, paths);
        return new GraphPathResult(true, "OK", "", List.copyOf(paths));
    }

    private void expand(GraphPathQuery query, PathState state, Deque<PathState> queue, List<GraphPath> paths) {
        if (state.edgeIds().size() >= query.maxHops()) return;
        for (GraphStorePort.Edge edge : store.outgoing(query.tenantId(), state.current())) {
            if (query.relation() != null && !query.relation().isBlank() && !query.relation().equals(edge.relation())) continue;
            if (state.visited().contains(edge.to())) continue;
            List<String> nodes = append(state.nodeIds(), edge.to());
            List<String> edges = append(state.edgeIds(), edge.id());
            List<String> relations = append(state.relations(), edge.relation());
            paths.add(new GraphPath(nodes, edges, relations));
            Set<String> visited = new HashSet<>(state.visited());
            visited.add(edge.to());
            queue.add(new PathState(edge.to(), nodes, edges, relations, Set.copyOf(visited)));
            if (paths.size() >= query.limit()) return;
        }
    }

    private boolean validAsset(KnowledgeAssetUpsertRequest request) {
        try {
            URI uri = URI.create(request.uri());
            return Set.of("https", "s3").contains(uri.getScheme()) && uri.getHost() != null
                    && Set.of("image/jpeg", "image/png", "image/webp").contains(request.mimeType())
                    && !invalidText(request.altText(), 500) && !invalidText(request.checksum(), 128);
        } catch (Exception ignored) { return false; }
    }
    private boolean validAttributes(Map<String, String> attributes) { return attributes != null && attributes.size() <= 20 && attributes.entrySet().stream().allMatch(e -> validTokens(e.getKey()) && !invalidText(e.getValue(), 500)); }
    private boolean validTokens(String... values) { return Arrays.stream(values).allMatch(value -> value != null && TOKEN.matcher(value).matches()); }
    private boolean invalidText(String value, int max) { return value == null || value.isBlank() || value.length() > max; }
    private <T> List<T> append(List<T> source, T value) { List<T> result = new ArrayList<>(source); result.add(value); return List.copyOf(result); }
    private GraphWriteResult invalid() { return new GraphWriteResult(false, "INVALID", "参数非法", 0); }
    private GraphWriteResult conflict(long version) { return new GraphWriteResult(false, "CONFLICT", "版本冲突", version); }
    private GraphWriteResult ok(long version) { return new GraphWriteResult(true, "OK", "", version); }
    private GraphPathResult invalidPaths() { return new GraphPathResult(false, "INVALID", "参数非法", List.of()); }
    private record PathState(String current, List<String> nodeIds, List<String> edgeIds, List<String> relations, Set<String> visited) { }
}
