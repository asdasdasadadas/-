package com.magnuschess.chess;

/** Ход. Превращение пешки всегда в ферзя. */
public record Move(int from, int to) {}
