/**
 * FuzzyAutoComplete.java
 * Driver for the DFA (Depth-Based Fuzzy Auto-Completion) system.
 *
 * Compile:  javac -d out src/*.java
 * Run:      java -cp out FuzzyAutoComplete
 */

import java.util.List;
import java.util.Scanner;

public class FuzzyAutoComplete {

    private static final String[] DATASET = {
        "algorithm", "array", "binary", "boolean", "buffer",
        "cache", "class", "compile", "compute", "data",
        "database", "dataset", "debug", "deploy", "encrypt",
        "function", "graph", "hash", "heap", "index",
        "integer", "interface", "java", "kernel", "lambda",
        "linear", "linked", "loop", "memory", "merge",
        "method", "network", "node", "object", "parse",
        "pointer", "prefix", "program", "query", "queue",
        "recursive", "search", "server", "sort", "stack",
        "string", "tree", "trie", "type", "variable"
    };

    public static void main(String[] args) {
        printBanner();

        // PHASE 1: Build the Trie
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("  PHASE 1: Building the Trie (Prefix Tree)");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  HOW THE TRIE WORKS:");
        System.out.println("  ┌──────────────────────────────────────────────────────┐");
        System.out.println("  │  A Trie stores words character-by-character.         │");
        System.out.println("  │  Words sharing a prefix share the same path.         │");
        System.out.println("  │                                                      │");
        System.out.println("  │       (root)                                         │");
        System.out.println("  │         │                                            │");
        System.out.println("  │        't'                                           │");
        System.out.println("  │         │                                            │");
        System.out.println("  │        'r'    <- shared prefix 'tr'                  │");
        System.out.println("  │        / \\                                           │");
        System.out.println("  │      'e'  'i'                                        │");
        System.out.println("  │       │    │                                         │");
        System.out.println("  │      'e'  'e'                                        │");
        System.out.println("  │    [tree] [trie]  <- marks complete words            │");
        System.out.println("  └──────────────────────────────────────────────────────┘");

        Trie trie = new Trie();
        System.out.println();
        System.out.println("  Inserting " + DATASET.length + " words...");
        System.out.println();
        for (int i = 0; i < DATASET.length; i++) {
            trie.insert(DATASET[i]);
            if (i % 5 == 0) System.out.print("    ");
            System.out.printf("%-16s", DATASET[i]);
            if ((i + 1) % 5 == 0 || i == DATASET.length - 1) System.out.println();
        }
        System.out.printf("%n  Done! Trie has %d words.%n", trie.getWordCount());
        System.out.println();
        System.out.println("  Trie structure (words starting with 't'):");
        System.out.println();
        printSubTrie(trie, 't');

        pauseForDemo("PHASE 2: How Fuzzy Matching Works");

        // PHASE 2: PED explanation
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("  PHASE 2: Prefix Edit Distance (PED)");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  PED counts minimum edits to match your query to a PREFIX.");
        System.out.println("  PED('progrm','program') = 1  (insert 'a')");
        System.out.println("  PED('dat','data')       = 0  (exact prefix)");
        System.out.println();
        System.out.println("  DP Matrix for PED('dat','data'):");
        System.out.println();
        PrefixEditDistance.printDPMatrix("dat", "data");

        pauseForDemo("PHASE 3: Interactive Autocomplete");

        // PHASE 3: Interactive mode
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("  PHASE 3: Interactive Fuzzy Autocomplete");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  Type a word (even misspelled!) to get suggestions.");
        System.out.println("  Examples: 'progrm', 'sarch', 'tre', 'hep', 'dat'");
        System.out.println("  Type 'demo' for preset examples, 'quit' to exit.");
        System.out.println();

        DFAAlgorithm dfa = new DFAAlgorithm(trie, false);
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("  >> Enter query: ");
            String input = scanner.nextLine().trim().toLowerCase();
            if (input.isEmpty()) continue;
            if (input.equals("quit") || input.equals("exit")) break;
            if (input.equals("demo")) { runPresetDemos(dfa); continue; }

            List<DFAAlgorithm.FuzzyResult> results = dfa.search(input, 5, 2);
            System.out.println();
            if (results.isEmpty()) {
                System.out.println("    No suggestions found.");
            } else {
                System.out.println("    Suggestions for \"" + input + "\":");
                for (int i = 0; i < results.size(); i++) {
                    DFAAlgorithm.FuzzyResult r = results.get(i);
                    String tag = r.ped == 0 ? "exact" : r.ped + " edit(s)";
                    System.out.printf("      %d. %-18s [%s]%n", i+1, r.word, tag);
                }
            }
            System.out.println();
        }

        // Show one verbose search before exiting
        System.out.println();
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("  PHASE 4: Detailed Algorithm Walkthrough");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println();
        System.out.println("  Showing internal state for query 'tre' (k=3, threshold=1):");
        System.out.println();

        DFAAlgorithm dfaVerbose = new DFAAlgorithm(trie, true);
        dfaVerbose.search("tre", 3, 1);

        printSummary();
        scanner.close();
    }

    private static void runPresetDemos(DFAAlgorithm dfa) {
        System.out.println();
        String[][] demos = {
            {"dat",    "data, database, dataset",  "Exact prefix (PED=0)"},
            {"progrm", "program",                  "Missing 'a' (PED=1)"},
            {"sarch",  "search",                   "Missing 'e' (PED=1)"},
            {"tre",    "tree, trie",               "Short prefix"},
            {"hep",    "heap",                     "Missing 'a' (PED=1)"},
        };
        for (String[] d : demos) {
            System.out.printf("  Query: \"%-8s -> Expected: %-25s [%s]%n", d[0]+"\"", d[1], d[2]);
            List<DFAAlgorithm.FuzzyResult> r = dfa.search(d[0], 5, 2);
            System.out.print("    Results: ");
            for (int i = 0; i < r.size(); i++) {
                if (i > 0) System.out.print(", ");
                System.out.printf("%s(PED=%d)", r.get(i).word, r.get(i).ped);
            }
            System.out.println("\n");
        }
    }

    private static void printSubTrie(Trie trie, char c) {
        TrieNode root = trie.getRoot();
        TrieNode sub = root.getChild(c);
        if (sub == null) return;
        System.out.println("    (root)");
        System.out.println("      |");
        System.out.println("     '" + c + "'");
        printSubTrieHelper(sub, "      ");
    }

    private static void printSubTrieHelper(TrieNode node, String indent) {
        java.util.List<TrieNode> kids = new java.util.ArrayList<>(node.getChildren().values());
        kids.sort((a, b) -> Character.compare(a.getCharacter(), b.getCharacter()));
        for (int i = 0; i < kids.size(); i++) {
            TrieNode child = kids.get(i);
            boolean last = (i == kids.size() - 1);
            String conn = last ? "\\-- " : "|-- ";
            String label = "'" + child.getCharacter() + "'";
            if (child.isEndOfWord()) label += " * [\"" + child.getPrefix() + "\"]";
            System.out.println(indent + conn + label);
            printSubTrieHelper(child, indent + (last ? "    " : "|   "));
        }
    }

    private static void pauseForDemo(String next) {
        System.out.println();
        System.out.println("  [Press ENTER to continue to: " + next + "]");
        try {
            System.in.read();
            while (System.in.available() > 0) System.in.read();
        } catch (Exception e) {}
    }

    private static void printBanner() {
        System.out.println();
        System.out.println("================================================================");
        System.out.println("  FUZZY AUTO-COMPLETION using Trie + Min-Heap");
        System.out.println("  Course: Advanced Data Structures (ADS)");
        System.out.println("  Algorithm: DFA (Depth-Based Fuzzy Auto-Completion)");
        System.out.println("  Reference: AbdelNaby et al., Alex. Eng. Journal 2022");
        System.out.println("================================================================");
        System.out.println();
    }

    private static void printSummary() {
        System.out.println();
        System.out.println("================================================================");
        System.out.println("  HOW IT ALL WORKS TOGETHER");
        System.out.println("================================================================");
        System.out.println("  1. TRIE stores words sharing prefixes efficiently");
        System.out.println("  2. MIN-HEAP picks the most promising node (lowest PED) first");
        System.out.println("  3. PED COLUMN reuses parent's DP computation -> O(|query|)/node");
        System.out.println("  4. PRUNING skips subtrees where PED > threshold");
        System.out.println("  5. EARLY STOP once top-k results are guaranteed");
        System.out.println("================================================================");
        System.out.println("  Thank you for watching!");
        System.out.println();
    }
}
