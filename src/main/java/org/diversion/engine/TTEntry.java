package org.diversion.engine;

public record TTEntry(long key, int bestMove, int depth, int score, TTNodeType type) {}
