package org.diversion.engine;

public record BoardState(int castlingRights, int enPassantTarget, int halfmoveClock, int capturedType) {}
