/**
 * PrefixEditDistance.java
 * ─────────────────────────────────────────────────────────────────────────────
 * Implements Prefix Edit Distance (PED) computation.
 *
 * Unlike standard Levenshtein edit distance which compares two complete
 * strings, PED computes the minimum number of single-character edit
 * operations (insertions, deletions, substitutions) needed to transform
 * a query string into a PREFIX of a target string stored in the Trie.
 *
 * Formally:
 *   PED(q, s) = min { ED(q, s') | s' is a prefix of s }
 *
 * This is crucial for auto-completion because the user's query is compared
 * against prefixes of dictionary words, not the full words themselves.
 *
 * The DP matrix is computed column-by-column as we descend the Trie,
 * reusing the previous column to avoid recomputation. The PED is the
 * minimum value in the last row of the DP table (or equivalently, the
 * minimum value in the final column).
 *
 * Reference: AbdelNaby et al., "Towards efficient top-k fuzzy
 *            auto-completion queries", Alexandria Eng. Journal, 2020/2022.
 * ─────────────────────────────────────────────────────────────────────────────
 */

public class PrefixEditDistance {

    /**
     * Computes the full Prefix Edit Distance between a query and a
     * Trie prefix string using standard DP (Levenshtein-style).
     *
     * PED(query, prefix) = minimum value in the last column of the
     * DP matrix, which represents the best way to transform the query
     * into any prefix of the target that ends at 'prefix'.
     *
     * @param query  the user's fuzzy query string
     * @param prefix the Trie prefix (path from root to current node)
     * @return the prefix edit distance
     */
    public static int computePED(String query, String prefix) {
        int m = query.length();   // rows
        int n = prefix.length();  // columns

        // DP table: dp[i][j] = edit distance between query[0..i-1] and prefix[0..j-1]
        int[][] dp = new int[m + 1][n + 1];

        // Base case: transforming empty query into prefix[0..j-1] costs 0
        // because we allow prefix matching (any prefix is acceptable)
        for (int j = 0; j <= n; j++) {
            dp[0][j] = 0;  // ← KEY DIFFERENCE from standard ED
        }

        // Base case: transforming query[0..i-1] into empty string costs i deletions
        for (int i = 0; i <= m; i++) {
            dp[i][0] = i;
        }

        // Fill the DP table
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (query.charAt(i - 1) == prefix.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];  // characters match, no cost
                } else {
                    dp[i][j] = 1 + Math.min(
                        dp[i - 1][j - 1],  // substitution
                        Math.min(
                            dp[i - 1][j],   // deletion from query
                            dp[i][j - 1]    // insertion into query
                        )
                    );
                }
            }
        }

        // PED = minimum value in the last row (row m)
        // This represents: among all prefixes of 'prefix', which gives
        // the smallest edit distance to the full query?
        int ped = dp[m][0];
        for (int j = 1; j <= n; j++) {
            ped = Math.min(ped, dp[m][j]);
        }

        return ped;
    }

    /**
     * Computes PED and also returns the full DP column for the current
     * Trie node. This column can be passed to child nodes to avoid
     * recomputing the entire matrix (incremental computation).
     *
     * @param query      the user's fuzzy query
     * @param prevColumn the DP column from the parent node
     * @param edgeChar   the character on the edge from parent to this node
     * @return the new DP column for this node
     */
    public static int[] computeColumnIncremental(String query, int[] prevColumn, char edgeChar) {
        int m = query.length();
        int[] column = new int[m + 1];

        // dp[0][j] = 0 for PED (any prefix of the target can be free)
        column[0] = 0;

        for (int i = 1; i <= m; i++) {
            if (query.charAt(i - 1) == edgeChar) {
                column[i] = prevColumn[i - 1];  // match
            } else {
                column[i] = 1 + Math.min(
                    prevColumn[i - 1],   // substitution
                    Math.min(
                        prevColumn[i],   // deletion
                        column[i - 1]    // insertion
                    )
                );
            }
        }

        return column;
    }

    /**
     * Extracts the PED value from a DP column.
     * The PED is the value in the last cell (row m), which represents
     * the edit distance considering the full query against this prefix.
     *
     * @param column the DP column
     * @return the PED value
     */
    public static int getPEDFromColumn(int[] column) {
        return column[column.length - 1];
    }

    /**
     * Returns the minimum value across the DP column, EXCLUDING index 0.
     *
     * Why skip index 0? In PED computation, column[0] is always 0
     * (the empty query prefix trivially matches any Trie prefix).
     * This doesn't tell us anything about actual query matching.
     *
     * The values column[1..m] represent the best edit distance for
     * each partial query consumption. If min(column[1..m]) > threshold,
     * then no descendant of this node can possibly achieve PED ≤ threshold,
     * and the entire subtree can be safely pruned.
     *
     * @param column the DP column
     * @return the minimum value in column[1..m] (pruning lower bound)
     */
    public static int getMinInColumn(int[] column) {
        if (column.length <= 1) return Integer.MAX_VALUE;
        int min = column[1];
        for (int i = 2; i < column.length; i++) {
            min = Math.min(min, column[i]);
        }
        return min;
    }

    /**
     * Builds the initial DP column for the root node.
     * Column[i] = i (cost of deleting i characters from query to match empty prefix).
     *
     * @param queryLength length of the query string
     * @return the root DP column
     */
    public static int[] buildRootColumn(int queryLength) {
        int[] column = new int[queryLength + 1];
        for (int i = 0; i <= queryLength; i++) {
            column[i] = i;
        }
        return column;
    }

    /**
     * Prints a formatted DP matrix for educational / debugging purposes.
     *
     * @param query  the query string
     * @param prefix the prefix string
     */
    public static void printDPMatrix(String query, String prefix) {
        int m = query.length();
        int n = prefix.length();
        int[][] dp = new int[m + 1][n + 1];

        for (int j = 0; j <= n; j++) dp[0][j] = 0;
        for (int i = 0; i <= m; i++) dp[i][0] = i;

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                if (query.charAt(i - 1) == prefix.charAt(j - 1)) {
                    dp[i][j] = dp[i - 1][j - 1];
                } else {
                    dp[i][j] = 1 + Math.min(dp[i - 1][j - 1],
                                   Math.min(dp[i - 1][j], dp[i][j - 1]));
                }
            }
        }

        System.out.println("  ┌─────── PED DP Matrix ───────┐");
        System.out.printf("  │ Query:  \"%s\"%n", query);
        System.out.printf("  │ Prefix: \"%s\"%n", prefix);
        System.out.println("  └────────────────────────────────┘");

        // Header row
        System.out.print("       ε  ");
        for (char c : prefix.toCharArray()) {
            System.out.printf("%-4c", c);
        }
        System.out.println();

        // Separator
        System.out.print("     ");
        for (int j = 0; j <= n; j++) System.out.print("────");
        System.out.println();

        for (int i = 0; i <= m; i++) {
            char rowLabel = (i == 0) ? 'ε' : query.charAt(i - 1);
            System.out.printf("  %c │ ", rowLabel);
            for (int j = 0; j <= n; j++) {
                System.out.printf("%-4d", dp[i][j]);
            }
            System.out.println();
        }

        int ped = dp[m][0];
        for (int j = 1; j <= n; j++) ped = Math.min(ped, dp[m][j]);
        System.out.println("  ──────────────────────────────────");
        System.out.println("  PED = min of last row = " + ped);
        System.out.println();
    }
}
