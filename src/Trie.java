/**
 * Trie.java
 * ─────────────────────────────────────────────────────────────────────────────
 * A standard Trie (prefix tree) used to index a dictionary of strings.
 *
 * Operations:
 *   • insert(word)              – O(m) per word, m = word length
 *   • search(word)              – exact lookup
 *   • startsWith(prefix)        – prefix existence check
 *   • collectAllWords(node)     – DFS to gather all words in a subtree
 *   • printTrie()               – visual dump for debugging
 *
 * The Trie is the core indexing structure used by the DFA algorithm.
 * Every string in the dataset is inserted here, and the DFA algorithm
 * traverses it using a Min-Heap to locate top-k fuzzy matches.
 *
 * Reference: AbdelNaby et al., "Towards efficient top-k fuzzy
 *            auto-completion queries", Alexandria Eng. Journal, 2020/2022.
 * ─────────────────────────────────────────────────────────────────────────────
 */

import java.util.ArrayList;
import java.util.List;

public class Trie {

    /** Sentinel root node (depth 0, character '\0', empty prefix). */
    private final TrieNode root;

    /** Total number of words inserted into the Trie. */
    private int wordCount;

    // ─── Constructor ────────────────────────────────────────────────────

    public Trie() {
        this.root = new TrieNode('\0', 0, "");
        this.wordCount = 0;
    }

    // ─── Core Operations ────────────────────────────────────────────────

    /**
     * Inserts a word into the Trie.
     * Creates new TrieNode objects along the path as needed.
     *
     * @param word the word to insert (converted to lowercase)
     */
    public void insert(String word) {
        if (word == null || word.isEmpty()) return;

        word = word.toLowerCase().trim();
        TrieNode current = root;

        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (!current.hasChild(c)) {
                String newPrefix = current.getPrefix() + c;
                TrieNode newNode = new TrieNode(c, i + 1, newPrefix);
                current.addChild(c, newNode);
            }
            current = current.getChild(c);
        }

        if (!current.isEndOfWord()) {
            current.setEndOfWord(true);
            wordCount++;
        }
    }

    /**
     * Checks if the exact word exists in the Trie.
     *
     * @param word the word to look up
     * @return true if the word is present
     */
    public boolean search(String word) {
        TrieNode node = findNode(word);
        return node != null && node.isEndOfWord();
    }

    /**
     * Checks whether any word in the Trie starts with the given prefix.
     *
     * @param prefix the prefix to check
     * @return true if at least one word has this prefix
     */
    public boolean startsWith(String prefix) {
        return findNode(prefix) != null;
    }

    /**
     * Traverses the Trie to the node representing the given string.
     *
     * @param str the string whose node we want
     * @return the TrieNode, or null if the path does not exist
     */
    public TrieNode findNode(String str) {
        if (str == null) return null;
        str = str.toLowerCase().trim();
        TrieNode current = root;
        for (char c : str.toCharArray()) {
            current = current.getChild(c);
            if (current == null) return null;
        }
        return current;
    }

    /**
     * Collects all complete words in the subtree rooted at the given node.
     * Uses a depth-first traversal.
     *
     * @param node the subtree root
     * @return list of all words reachable from this node
     */
    public List<String> collectAllWords(TrieNode node) {
        List<String> words = new ArrayList<>();
        if (node == null) return words;
        collectAllWordsHelper(node, words);
        return words;
    }

    private void collectAllWordsHelper(TrieNode node, List<String> words) {
        if (node.isEndOfWord()) {
            words.add(node.getPrefix());
        }
        for (TrieNode child : node.getChildren().values()) {
            collectAllWordsHelper(child, words);
        }
    }

    // ─── Accessors ──────────────────────────────────────────────────────

    public TrieNode getRoot() {
        return root;
    }

    public int getWordCount() {
        return wordCount;
    }

    // ─── Visualization ──────────────────────────────────────────────────

    /**
     * Prints the entire Trie structure to the console for debugging.
     */
    public void printTrie() {
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║                      TRIE STRUCTURE                         ║");
        System.out.println("║  Total words indexed: " + String.format("%-37d", wordCount) + "║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
        printTrieHelper(root, "", true);
        System.out.println();
    }

    private void printTrieHelper(TrieNode node, String indent, boolean isLast) {
        String connector = isLast ? "└── " : "├── ";
        String label;

        if (node == root) {
            label = "(ROOT)";
            System.out.println("  " + label);
        } else {
            label = "'" + node.getCharacter() + "'";
            if (node.isEndOfWord()) {
                label += " ★ [\"" + node.getPrefix() + "\"]";
            }
            System.out.println("  " + indent + connector + label);
        }

        List<TrieNode> childList = new ArrayList<>(node.getChildren().values());
        // Sort children alphabetically for consistent display
        childList.sort((a, b) -> Character.compare(a.getCharacter(), b.getCharacter()));

        for (int i = 0; i < childList.size(); i++) {
            String nextIndent = indent + (isLast ? "    " : "│   ");
            printTrieHelper(childList.get(i), nextIndent, i == childList.size() - 1);
        }
    }
}
