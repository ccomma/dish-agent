package com.example.dish.memory.retrieval;

import com.example.dish.memory.model.MemoryEntry;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Reciprocal Rank Fusion 融合器。
 *
 * <p>该类基于各通道内的相对排名融合候选，不假设向量与 BM25 分数处于同一量纲。</p>
 */
@Component
public class RrfFusion {

    private static final int RANK_CONSTANT = 60;

    public List<ScoredDocument> fuse(List<List<ScoredDocument>> channelResults) {
        Map<String, FusedCandidate> candidates = new LinkedHashMap<>();
        for (List<ScoredDocument> channelResult : channelResults) {
            if (channelResult == null) {
                continue;
            }
            int rank = 1;
            for (ScoredDocument document : channelResult) {
                if (document == null || document.entry() == null) {
                    continue;
                }
                String key = document.entry().entryId();
                FusedCandidate candidate = candidates.computeIfAbsent(key, ignored -> new FusedCandidate(document.entry()));
                candidate.score += 1.0 / (RANK_CONSTANT + rank);
                if (document.retrievalSource() != null && !document.retrievalSource().isBlank()) {
                    candidate.sources.add(document.retrievalSource());
                }
                rank++;
            }
        }
        return candidates.values().stream()
                .sorted(Comparator.comparingDouble(FusedCandidate::score).reversed()
                        .thenComparing(candidate -> candidate.entry.sequence(), Comparator.reverseOrder()))
                .map(this::toScoredDocument)
                .toList();
    }

    private ScoredDocument toScoredDocument(FusedCandidate candidate) {
        String retrievalSource = String.join("+", candidate.sources);
        MemoryEntry entry = candidate.entry;
        MemoryEntry fusedEntry = new MemoryEntry(
                entry.entryId(), entry.memoryLayer(), entry.memoryType(), entry.content(), entry.metadata(),
                entry.traceId(), entry.createdAt(), entry.sequence(), retrievalSource
        );
        return new ScoredDocument(fusedEntry, candidate.score, retrievalSource);
    }

    private static final class FusedCandidate {

        private final MemoryEntry entry;
        private final Set<String> sources = new LinkedHashSet<>();
        private double score;

        private FusedCandidate(MemoryEntry entry) {
            this.entry = Objects.requireNonNull(entry);
        }

        private double score() {
            return score;
        }
    }
}
