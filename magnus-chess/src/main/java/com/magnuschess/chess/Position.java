package com.magnuschess.chess;

import java.util.ArrayList;
import java.util.List;

/** Позиция. Клетка = rank*8+file, rank 0 = 1-я горизонталь. Белые > 0, чёрные < 0. */
public final class Position {
    public static final int P = 1, N = 2, B = 3, R = 4, Q = 5, K = 6;
    private static final int[][] KN = {{1,2},{2,1},{2,-1},{1,-2},{-1,-2},{-2,-1},{-2,1},{-1,2}};

    public final int[] b = new int[64];
    public boolean white = true;
    public boolean wK = true, wQ = true, bK = true, bQ = true;
    public int ep = -1;

    public static Position start() {
        Position p = new Position();
        int[] back = {R, N, B, Q, K, B, N, R};
        for (int f = 0; f < 8; f++) {
            p.b[f] = back[f];
            p.b[8 + f] = P;
            p.b[48 + f] = -P;
            p.b[56 + f] = -back[f];
        }
        return p;
    }

    public Position copy() {
        Position c = new Position();
        System.arraycopy(b, 0, c.b, 0, 64);
        c.white = white; c.wK = wK; c.wQ = wQ; c.bK = bK; c.bQ = bQ; c.ep = ep;
        return c;
    }

    private static boolean in(int f, int r) { return f >= 0 && f < 8 && r >= 0 && r < 8; }

    public boolean attacked(int sq, boolean byWhite) {
        int s = byWhite ? 1 : -1;
        int f = sq & 7, r = sq >> 3;
        int pr = r - s;
        if (pr >= 0 && pr < 8) {
            for (int df = -1; df <= 1; df += 2) {
                int pf = f + df;
                if (pf >= 0 && pf < 8 && b[pr * 8 + pf] == s * P) return true;
            }
        }
        for (int[] d : KN) {
            int nf = f + d[0], nr = r + d[1];
            if (in(nf, nr) && b[nr * 8 + nf] == s * N) return true;
        }
        for (int dr = -1; dr <= 1; dr++) {
            for (int df = -1; df <= 1; df++) {
                if (dr == 0 && df == 0) continue;
                int nf = f + df, nr = r + dr;
                if (in(nf, nr) && b[nr * 8 + nf] == s * K) return true;
                boolean diag = dr != 0 && df != 0;
                int x = nf, y = nr;
                while (in(x, y)) {
                    int v = b[y * 8 + x];
                    if (v != 0) {
                        if (v == s * Q || (diag && v == s * B) || (!diag && v == s * R)) return true;
                        break;
                    }
                    x += df; y += dr;
                }
            }
        }
        return false;
    }

    public boolean inCheck(boolean side) {
        int k = side ? K : -K;
        for (int i = 0; i < 64; i++) if (b[i] == k) return attacked(i, !side);
        return false;
    }

    private void addIf(List<Move> out, int from, int nf, int nr, int s) {
        if (!in(nf, nr)) return;
        int to = nr * 8 + nf;
        if (b[to] * s <= 0) out.add(new Move(from, to));
    }

    private void slide(List<Move> out, int from, int df, int dr, int s) {
        int x = (from & 7) + df, y = (from >> 3) + dr;
        while (in(x, y)) {
            int v = b[y * 8 + x];
            if (v * s > 0) break;
            out.add(new Move(from, y * 8 + x));
            if (v != 0) break;
            x += df; y += dr;
        }
    }

    private void pseudo(List<Move> out) {
        int s = white ? 1 : -1;
        for (int sq = 0; sq < 64; sq++) {
            int v = b[sq];
            if (v * s <= 0) continue;
            int t = Math.abs(v), f = sq & 7, r = sq >> 3;
            switch (t) {
                case P -> {
                    int nr = r + s;
                    if (nr < 0 || nr > 7) break;
                    if (b[nr * 8 + f] == 0) {
                        out.add(new Move(sq, nr * 8 + f));
                        int startRank = white ? 1 : 6;
                        if (r == startRank && b[(nr + s) * 8 + f] == 0) out.add(new Move(sq, (nr + s) * 8 + f));
                    }
                    for (int df = -1; df <= 1; df += 2) {
                        int nf = f + df;
                        if (nf < 0 || nf > 7) continue;
                        int to = nr * 8 + nf;
                        if (b[to] * s < 0 || to == ep) out.add(new Move(sq, to));
                    }
                }
                case N -> { for (int[] d : KN) addIf(out, sq, f + d[0], r + d[1], s); }
                case B -> { for (int df = -1; df <= 1; df += 2) for (int dr = -1; dr <= 1; dr += 2) slide(out, sq, df, dr, s); }
                case R -> { slide(out, sq, 1, 0, s); slide(out, sq, -1, 0, s); slide(out, sq, 0, 1, s); slide(out, sq, 0, -1, s); }
                case Q -> {
                    for (int df = -1; df <= 1; df++) for (int dr = -1; dr <= 1; dr++)
                        if (df != 0 || dr != 0) slide(out, sq, df, dr, s);
                }
                case K -> {
                    for (int df = -1; df <= 1; df++) for (int dr = -1; dr <= 1; dr++)
                        if (df != 0 || dr != 0) addIf(out, sq, f + df, r + dr, s);
                    if (white && sq == 4) {
                        if (wK && b[5] == 0 && b[6] == 0 && b[7] == R
                                && !attacked(4, false) && !attacked(5, false) && !attacked(6, false)) out.add(new Move(4, 6));
                        if (wQ && b[1] == 0 && b[2] == 0 && b[3] == 0 && b[0] == R
                                && !attacked(4, false) && !attacked(3, false) && !attacked(2, false)) out.add(new Move(4, 2));
                    } else if (!white && sq == 60) {
                        if (bK && b[61] == 0 && b[62] == 0 && b[63] == -R
                                && !attacked(60, true) && !attacked(61, true) && !attacked(62, true)) out.add(new Move(60, 62));
                        if (bQ && b[57] == 0 && b[58] == 0 && b[59] == 0 && b[56] == -R
                                && !attacked(60, true) && !attacked(59, true) && !attacked(58, true)) out.add(new Move(60, 58));
                    }
                }
                default -> {}
            }
        }
    }

    public Position apply(Move m) {
        Position c = copy();
        int v = c.b[m.from()];
        int t = Math.abs(v), s = v > 0 ? 1 : -1;
        int fromF = m.from() & 7, toF = m.to() & 7;
        if (t == P && toF != fromF && c.b[m.to()] == 0) c.b[(m.from() >> 3) * 8 + toF] = 0; // en passant
        c.b[m.to()] = v;
        c.b[m.from()] = 0;
        if (t == P && ((m.to() >> 3) == 7 || (m.to() >> 3) == 0)) c.b[m.to()] = s * Q;
        if (t == K && Math.abs(toF - fromF) == 2) {
            if (toF == 6) { c.b[m.to() - 1] = c.b[m.to() + 1]; c.b[m.to() + 1] = 0; }
            else { c.b[m.to() + 1] = c.b[m.to() - 2]; c.b[m.to() - 2] = 0; }
        }
        if (t == K) { if (s > 0) { c.wK = false; c.wQ = false; } else { c.bK = false; c.bQ = false; } }
        if (m.from() == 0 || m.to() == 0) c.wQ = false;
        if (m.from() == 7 || m.to() == 7) c.wK = false;
        if (m.from() == 56 || m.to() == 56) c.bQ = false;
        if (m.from() == 63 || m.to() == 63) c.bK = false;
        c.ep = (t == P && Math.abs(m.to() - m.from()) == 16) ? (m.from() + m.to()) / 2 : -1;
        c.white = !white;
        return c;
    }

    public List<Move> legal() {
        List<Move> ps = new ArrayList<>();
        pseudo(ps);
        List<Move> out = new ArrayList<>(ps.size());
        for (Move m : ps) if (!apply(m).inCheck(white)) out.add(m);
        return out;
    }

    public Move find(int from, int to) {
        for (Move m : legal()) if (m.from() == from && m.to() == to) return m;
        return null;
    }

    public enum Status { ONGOING, CHECKMATE, STALEMATE }

    public Status status() {
        if (!legal().isEmpty()) return Status.ONGOING;
        return inCheck(white) ? Status.CHECKMATE : Status.STALEMATE;
    }
}
