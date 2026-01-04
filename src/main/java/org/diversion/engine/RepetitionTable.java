package org.diversion.engine;

public class RepetitionTable {
    private final long[] table;
    private int size = 0;

    public RepetitionTable(int capacity) {
        table = new long[capacity];
    }

    public void push(long hash) {
        if (size < table.length) {
            table[size++] = hash;
        }
    }

    public void pop() {
        if (size > 0) {
            size--;
        }
    }

    public boolean contains(long hash) {
        int count = 0;
        for (int i = 0; i < size; i++) {
            if (table[i] == hash) {
                count++;
            }
            if (count >= 2) {
                return true;
            }
        }
        return false;
    }
}
