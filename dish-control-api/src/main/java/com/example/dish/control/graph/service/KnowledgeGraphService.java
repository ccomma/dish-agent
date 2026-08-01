package com.example.dish.control.graph.service;
import com.example.dish.control.graph.model.*;
public interface KnowledgeGraphService { GraphWriteResult upsertNode(KnowledgeNodeUpsertRequest r); GraphWriteResult upsertEdge(KnowledgeEdgeUpsertRequest r); GraphWriteResult upsertAsset(KnowledgeAssetUpsertRequest r); GraphWriteResult delete(GraphDeleteRequest r); GraphPathResult findPaths(GraphPathQuery q); }
