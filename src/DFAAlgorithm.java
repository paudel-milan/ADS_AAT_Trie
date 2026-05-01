/**
 * DFAAlgorithm.java
 * ─────────────────────────────────────────────────────────────────────────────
 * Depth-Based Fuzzy Auto-Completion (DFA) Algorithm
 *
 * Core implementation from:
 *   AbdelNaby et al., "Towards efficient top-k fuzzy auto-completion queries"
 *   Alexandria Engineering Journal, 2020/2022.
 *
 * ALGORITHM OVERVIEW:
 *   Uses a Min-Heap + Trie to find top-k dictionary words closest to a
 *   (possibly misspelled) query. The heap ensures we always explore the
 *   most promising node first (lowest Prefix Edit Distance).
 *
 * KEY OPTIMIZATIONS:
 *   1. Column-minimum pruning: skip subtrees that can't produce valid matches
 *   2. Early termination: stop when top-k results are guaranteed optimal
 *   3. Incremental PED: each child extends parent's DP column in O(|query|)
 * ─────────────────────────────────────────────────────────────────────────────
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class DFAAlgorithm {

    // ═══════════════════════════════════════════════════════════════════════
    // INNER CLASSES
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * HeapEntry: bundles a TrieNode with its PED and DP column.
     * The Min-Heap orders entries by PED (ascending), then depth (descending).
     */
    static class HeapEntry {
        final TrieNode node;
        final int ped;
        final int[] dpColumn;
        final String prefix;

        HeapEntry(TrieNode node, int ped, int[] dpColumn, String prefix) {
            this.node = node;
            this.ped = ped;
            this.dpColumn = dpColumn;
            this.prefix = prefix;
        }

        @Override
        public String toString() {
            return String.format("(prefix=\"%s\", PED=%d)", prefix, ped);
        }
    }

    /**
     * FuzzyResult: a matched word with its PED score.
     */
    static class FuzzyResult implements Comparable<FuzzyResult> {
        final String word;
        final int ped;

        FuzzyResult(String word, int ped) {
            this.word = word;
            this.ped = ped;
        }

        @Override
        public int compareTo(FuzzyResult other) {
            if (this.ped != other.ped) return Integer.compare(this.ped, other.ped);
            return Integer.compare(this.word.length(), other.word.length());
        }

        @Override
        public String toString() {
            return String.format("\"%s\" (PED=%d)", word, ped);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // FIELDS
    // ═══════════════════════════════════════════════════════════════════════

    private final Trie trie;
    private final boolean verboseLogging;
    private int totalNodesVisited;
    private int totalNodesSkipped;

    public DFAAlgorithm(Trie trie, boolean verboseLogging) {
        this.trie = trie;
        this.verboseLogging = verboseLogging;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // MAIN SEARCH
    // ═══════════════════════════════════════════════════════════════════════

    public List<FuzzyResult> search(String query, int k, int threshold) {
        query = query.toLowerCase().trim();
        totalNodesVisited = 0;
        totalNodesSkipped = 0;

        // Min-Heap: ordered by PED ascending, then depth descending
        PriorityQueue<HeapEntry> minHeap = new PriorityQueue<>(
            Comparator.comparingInt((HeapEntry e) -> e.ped)
                      .thenComparing(Comparator.comparingInt((HeapEntry e) -> -e.node.getDepth()))
        );

        List<FuzzyResult> results = new ArrayList<>();

        // Build root DP column: [0, 1, 2, ..., |query|]
        int[] rootColumn = PrefixEditDistance.buildRootColumn(query.length());

        log("  [DFA] Query: \"%s\", k=%d, threshold=%d", query, k, threshold);
        log("  [DFA] Root DP column: %s", formatColumn(rootColumn));

        // Seed heap with root's children
        TrieNode root = trie.getRoot();
        int seeded = 0, seedPruned = 0;

        for (var entry : root.getChildren().entrySet()) {
            char c = entry.getKey();
            TrieNode child = entry.getValue();
            int[] childColumn = PrefixEditDistance.computeColumnIncremental(query, rootColumn, c);
            int ped = PrefixEditDistance.getPEDFromColumn(childColumn);
            int minInCol = PrefixEditDistance.getMinInColumn(childColumn);
            totalNodesVisited++;

            if (minInCol <= threshold) {
                minHeap.add(new HeapEntry(child, ped, childColumn, child.getPrefix()));
                seeded++;
            } else {
                totalNodesSkipped++;
                seedPruned++;
            }
        }

        log("  [DFA] Seeded %d children into heap (%d pruned)", seeded, seedPruned);

        // Main loop
        int iteration = 0;
        while (!minHeap.isEmpty()) {
            iteration++;
            HeapEntry current = minHeap.poll();

            // Early termination
            if (results.size() >= k) {
                int worstPED = results.get(results.size() - 1).ped;
                if (current.ped > worstPED) {
                    log("  [DFA] Iter %d: EARLY STOP - heap min PED(%d) > worst result PED(%d)",
                        iteration, current.ped, worstPED);
                    break;
                }
            }

            // Log key iterations (first 15, then every 10th, plus word-finds)
            boolean shouldLog = iteration <= 15 || iteration % 10 == 0;

            if (shouldLog) {
                log("  [DFA] Iter %d: Extract \"%s\" (PED=%d) | heap=%d",
                    iteration, current.prefix, current.ped, minHeap.size());
            }

            // Check if this node is a complete word
            if (current.node.isEndOfWord() && current.ped <= threshold) {
                results.add(new FuzzyResult(current.prefix, current.ped));
                results.sort(FuzzyResult::compareTo);
                if (results.size() > k) {
                    results = new ArrayList<>(results.subList(0, k));
                }
                log("  [DFA]   >> FOUND: \"%s\" (PED=%d) | results=%d/%d",
                    current.prefix, current.ped, results.size(), k);
            }

            // Expand children
            for (var childEntry : current.node.getChildren().entrySet()) {
                char c = childEntry.getKey();
                TrieNode childNode = childEntry.getValue();
                int[] childColumn = PrefixEditDistance.computeColumnIncremental(
                    query, current.dpColumn, c);
                int childPED = PrefixEditDistance.getPEDFromColumn(childColumn);
                int minInCol = PrefixEditDistance.getMinInColumn(childColumn);
                totalNodesVisited++;

                if (minInCol <= threshold) {
                    minHeap.add(new HeapEntry(childNode, childPED, childColumn, childNode.getPrefix()));
                } else {
                    totalNodesSkipped++;
                }
            }
        }

        results.sort(FuzzyResult::compareTo);
        if (results.size() > k) {
            results = new ArrayList<>(results.subList(0, k));
        }

        log("  [DFA] Done: %d iterations, %d visited, %d pruned, %d results",
            iteration, totalNodesVisited, totalNodesSkipped, results.size());

        return results;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // LOGGING HELPERS
    // ═══════════════════════════════════════════════════════════════════════

    private void log(String format, Object... args) {
        if (verboseLogging) {
            System.out.printf(format + "%n", args);
        }
    }

    private String formatColumn(int[] column) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < column.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(column[i]);
        }
        sb.append("]");
        return sb.toString();
    }
}
