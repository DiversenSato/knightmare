package org.diversion.engine;

public class TranspositionTable {
    private final TTEntry[] table;

    public TranspositionTable(int bytes) {
        table = new TTEntry[bytes];
    }

    private int index(long key) {
        return (int)((key & 0xFFFF) % table.length);
    }

    public void put(long key, int bestMove, int depth, int score, TTNodeType type) {
        TTEntry prev = table[index(key)];
        if (prev != null && prev.key() == key && prev.depth() > depth) return;

        table[index(key)] = new TTEntry(key, bestMove, depth, score, type);
    }

    public TTEntry get(long key, int depth) {
        TTEntry entry = table[index(key)];
        if (entry != null && entry.key() == key) {
            if (entry.depth() < depth) return null;

            return entry;
        }
        return null;
    }
}
