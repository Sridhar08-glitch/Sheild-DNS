package com.holoraperformance.shielddns.core.matcher

import com.holoraperformance.shielddns.util.DomainUtils
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream

/**
 * A reverse-label domain trie.
 *
 * Domains are stored as their reversed label sequence, so "ads.example.com" is
 * the path `com -> example -> ads`. This groups every domain under a shared TLD
 * branch and makes subtree (subdomain) blocking a single flag check.
 *
 * Blocking semantics:
 *   * [insert] ("example.com") blocks the exact domain **and** every subdomain
 *     of it (the conventional DNS-blocker behaviour, matching how hosts-style and
 *     `||example.com^` rules behave at the DNS layer).
 *   * [insertWildcard] ("*.tracking.com") blocks only **subdomains** of the
 *     parent, leaving the parent itself resolvable.
 *
 * Path compression: after [build]/[insert], single-child non-terminal chains are
 * collapsed via [compress] into the parent's edge label (`a.b` style keys),
 * which removes the long unique-suffix tails that dominate real blocklists
 * (~50–60% fewer nodes). Lookup re-splits compressed keys transparently, so the
 * matching contract is identical compressed or not.
 *
 * Thread-safety: built once on a background thread; thereafter read-only.
 */
class DomainTrie {

    private class Node {
        // Children keyed by a single label, or by a dot-joined run of labels once
        // path-compressed (e.g. "doubleclick.net" might compress to one edge).
        var children: HashMap<String, Node>? = null
        // This exact domain is blocked.
        var exactBlock: Boolean = false
        // Everything strictly below this node is blocked (set by wildcard rules
        // and implied by exact blocks, which also block subdomains).
        var subtreeBlock: Boolean = false

        fun child(label: String): Node? = children?.get(label)

        fun getOrCreate(label: String): Node {
            val map = children ?: HashMap<String, Node>(2).also { children = it }
            return map.getOrPut(label) { Node() }
        }
    }

    private val root = Node()
    var size: Long = 0L
        private set

    /** Insert a domain that blocks the exact name and all of its subdomains. */
    fun insert(domain: String) {
        val normalized = DomainUtils.normalize(domain)
        if (normalized.isEmpty()) return
        val labels = DomainUtils.reversedLabels(normalized)
        if (labels.isEmpty()) return
        var node = root
        for (label in labels) {
            node = node.getOrCreate(label)
        }
        if (!node.exactBlock) {
            node.exactBlock = true
            node.subtreeBlock = true // block subdomains too
            size++
        }
    }

    /**
     * Insert a wildcard rule "*.parent" (caller passes the parent, e.g.
     * "tracking.com" for "*.tracking.com"). Blocks every subdomain of parent but
     * not parent itself.
     */
    fun insertWildcard(parent: String) {
        val normalized = DomainUtils.normalize(parent)
        if (normalized.isEmpty()) return
        val labels = DomainUtils.reversedLabels(normalized)
        if (labels.isEmpty()) return
        var node = root
        for (label in labels) {
            node = node.getOrCreate(label)
        }
        if (!node.subtreeBlock) {
            node.subtreeBlock = true
            size++
        }
    }

    /** Remove every entry, returning the trie to an empty state. */
    fun reset() {
        root.children = null
        root.exactBlock = false
        root.subtreeBlock = false
        size = 0L
    }

    /** Build from a sequence of raw blocklist domains (already de-duplicated upstream). */
    fun build(domains: Sequence<String>) {
        for (d in domains) {
            val t = d.trim()
            if (t.isEmpty()) continue
            if (t.startsWith("*.")) insertWildcard(t.substring(2)) else insert(t)
        }
        compress()
    }

    /**
     * Returns true if [host] is blocked. Walks the reversed labels; a hit occurs
     * when an ancestor marks [subtreeBlock] (the query is a subdomain of a
     * blocked name) or the terminal node sets [exactBlock]/[subtreeBlock].
     */
    fun contains(host: String): Boolean {
        val domain = DomainUtils.normalize(host)
        if (domain.isEmpty()) return false
        val labels = DomainUtils.reversedLabels(domain)
        if (labels.isEmpty()) return false

        var node = root
        var index = 0
        while (index < labels.size) {
            val label = labels[index]
            // Resolve the next edge, which may be a compressed multi-label key.
            val (next, consumed) = matchEdge(node, labels, index) ?: return false
            val isTerminalSegment = (index + consumed) >= labels.size
            if (isTerminalSegment) {
                return next.exactBlock || next.subtreeBlock
            } else {
                // 'next' is an ancestor of the queried (deeper) domain.
                if (next.subtreeBlock) return true
            }
            node = next
            index += consumed
        }
        return false
    }

    /**
     * Find the edge out of [node] that matches the labels starting at [start].
     * Supports compressed edges whose key is several labels joined by '.'.
     * Returns the child node and how many labels it consumed, or null if no edge
     * matches the next label.
     */
    private fun matchEdge(node: Node, labels: List<String>, start: Int): Pair<Node, Int>? {
        val map = node.children ?: return null
        // Fast path: a single-label edge.
        val single = map[labels[start]]
        if (single != null) return Pair(single, 1)
        // Compressed edges: keys can be "label2.label1" runs. We test progressively
        // longer joins. Most maps are tiny so this stays cheap.
        if (map.size > 0) {
            var consumed = 2
            var key = labels[start]
            while (start + consumed - 1 < labels.size) {
                key = key + "." + labels[start + consumed - 1]
                val hit = map[key]
                if (hit != null) return Pair(hit, consumed)
                consumed++
            }
        }
        return null
    }

    /** Collapse single-child, non-terminal chains to cut node count. */
    fun compress() {
        compressNode(root)
    }

    private fun compressNode(node: Node) {
        val map = node.children ?: return
        val newEntries = HashMap<String, Node>(map.size)
        for ((label, child) in map) {
            var key = label
            var current = child
            // Merge while current is a pass-through: exactly one child, no block
            // flags of its own.
            while (!current.exactBlock && !current.subtreeBlock) {
                val cmap = current.children ?: break
                if (cmap.size != 1) break
                val (cLabel, cChild) = cmap.entries.first()
                key = "$key.$cLabel"
                current = cChild
            }
            compressNode(current)
            newEntries[key] = current
        }
        node.children = newEntries
    }

    // --- Serialisation --------------------------------------------------------

    fun writeTo(out: OutputStream) {
        DataOutputStream(out.buffered()).use { dos ->
            dos.writeInt(MAGIC)
            dos.writeInt(VERSION)
            dos.writeLong(size)
            writeNode(dos, root)
            dos.flush()
        }
    }

    private fun writeNode(dos: DataOutputStream, node: Node) {
        var flags = 0
        if (node.exactBlock) flags = flags or FLAG_EXACT
        if (node.subtreeBlock) flags = flags or FLAG_SUBTREE
        dos.writeByte(flags)
        val map = node.children
        if (map == null) {
            dos.writeInt(0)
        } else {
            dos.writeInt(map.size)
            for ((label, child) in map) {
                dos.writeUTF(label)
                writeNode(dos, child)
            }
        }
    }

    companion object {
        private const val MAGIC = 0x53445452 // "SDTR"
        private const val VERSION = 1
        private const val FLAG_EXACT = 0x1
        private const val FLAG_SUBTREE = 0x2

        fun readFrom(input: InputStream): DomainTrie {
            val trie = DomainTrie()
            DataInputStream(input.buffered()).use { dis ->
                val magic = dis.readInt()
                require(magic == MAGIC) { "Bad Trie magic: $magic" }
                val version = dis.readInt()
                require(version == VERSION) { "Unsupported Trie version: $version" }
                trie.size = dis.readLong()
                readNode(dis, trie.root)
            }
            return trie
        }

        private fun readNode(dis: DataInputStream, node: Node) {
            val flags = dis.readByte().toInt()
            node.exactBlock = (flags and FLAG_EXACT) != 0
            node.subtreeBlock = (flags and FLAG_SUBTREE) != 0
            val childCount = dis.readInt()
            if (childCount > 0) {
                val map = HashMap<String, Node>(childCount)
                repeat(childCount) {
                    val label = dis.readUTF()
                    val child = Node()
                    readNode(dis, child)
                    map[label] = child
                }
                node.children = map
            }
        }
    }
}
