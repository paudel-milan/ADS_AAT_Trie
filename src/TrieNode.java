/**
 * TrieNode.java
 * ─────────────────────────────────────────────────────────────────────────────
 * Represents a single node in the Trie (prefix tree).
 *
 * Each node stores:
 *   - A map of children keyed by character
 *   - A flag indicating whether this node marks the end of a complete word
 *   - The character label on the edge leading INTO this node
 *   - The depth of this node (distance from root)
 *   - The full prefix string from root to this node
 *
 * Reference: AbdelNaby et al., "Towards efficient top-k fuzzy
 *            auto-completion queries", Alexandria Eng. Journal, 2020/2022.
 * ─────────────────────────────────────────────────────────────────────────────
 */

import java.util.HashMap;
import java.util.Map;

public class TrieNode {

    /** Character label on the edge from parent → this node. '\0' for root. */
    private final char character;

    /** Depth in the Trie (root = 0, first-level children = 1, …). */
    private final int depth;

    /** The prefix string accumulated from the root to this node. */
    private final String prefix;

    /** True if a complete dictionary word ends at this node. */
    private boolean isEndOfWord;

    /** Child nodes, keyed by the edge character. */
    private final Map<Character, TrieNode> children;

    // ─── Constructor ────────────────────────────────────────────────────

    /**
     * Creates a new TrieNode.
     *
     * @param character the character labeling the incoming edge
     * @param depth     depth of this node in the Trie
     * @param prefix    the full prefix string from root to this node
     */
    public TrieNode(char character, int depth, String prefix) {
        this.character = character;
        this.depth = depth;
        this.prefix = prefix;
        this.isEndOfWord = false;
        this.children = new HashMap<>();
    }

    // ─── Accessors ──────────────────────────────────────────────────────

    public char getCharacter()              { return character; }
    public int  getDepth()                  { return depth; }
    public String getPrefix()               { return prefix; }
    public boolean isEndOfWord()            { return isEndOfWord; }
    public void setEndOfWord(boolean flag)  { isEndOfWord = flag; }
    public Map<Character, TrieNode> getChildren() { return children; }

    /**
     * Returns the child node for the given character, or null if absent.
     */
    public TrieNode getChild(char c) {
        return children.get(c);
    }

    /**
     * Adds (or overwrites) a child for the given character.
     */
    public void addChild(char c, TrieNode child) {
        children.put(c, child);
    }

    /**
     * Checks whether this node has a child for the given character.
     */
    public boolean hasChild(char c) {
        return children.containsKey(c);
    }

    /**
     * Returns true if this node is a leaf (no children).
     */
    public boolean isLeaf() {
        return children.isEmpty();
    }

    // ─── Display ────────────────────────────────────────────────────────

    @Override
    public String toString() {
        return String.format("TrieNode[char='%s', depth=%d, prefix=\"%s\", isWord=%b, children=%d]",
                character == '\0' ? "ROOT" : String.valueOf(character),
                depth, prefix, isEndOfWord, children.size());
    }
}
