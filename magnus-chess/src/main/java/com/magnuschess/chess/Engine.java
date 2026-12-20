package com.magnuschess.chess;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Простой шахматный движок: alpha-beta + поиск взятий. Сила регулируется глубиной и "шумом". */
public final class Engine {
    private static final int INF = 1_000_000;
    private static final int[] VAL = {0, 100, 320, 330, 500, 900, 0};

    private Engine() {}

    /** Оценка с точки зрения белых. */
    static int eval(Position p) {
        int score = 0;
        for (int sq = 0; sq < 64; sq++) {
            int v = p.b[sq];
            if (v == 0) continue;
            int t = Math.abs(v), f = sq & 7, r = sq >> 3;
            int cen = 7 - (Math.abs(2 * f - 7) + Math.abs(2 * r - 7)) / 2; // 0..6
            int val = VAL[t];
            if (t == Position.P) val += (v > 0 ? r : 7 - r) * 6 + cen * 2;
            else if (t == Position.N) val += cen * 7;
            else if (t == Position.B) val += cen * 4;
            else if (t == Position.Q) val += cen;
            score += v > 0 ? val : -val;
        }
        return score;
    }

    private static void order(List<Move> ms, Position p) {
        ms.sort((a, c) -> Integer.compare(score(c, p), score(a, p)));
    }

    private static int score(Move m, Position p) {
        int victim = Math.abs(p.b[m.to()]);
        return victim == 0 ? 0 : 10 * VAL[victim] - VAL[Math.abs(p.b[m.from()])];
    }

    private static int quiesce(Position p, int alpha, int beta, int qd) {
        int stand = (p.white ? 1 : -1) * eval(p);
        if (stand >= beta) return beta;
        if (stand > alpha) alpha = stand;
        if (qd == 0) return alpha;
        List<Move> caps = new ArrayList<>();
        for (Move m : p.legal()) if (p.b[m.to()] != 0) caps.add(m);
        order(caps, p);
        for (Move m : caps) {
            int sc = -quiesce(p.apply(m), -beta, -alpha, qd - 1);
            if (sc >= beta) return beta;
            if (sc > alpha) alpha = sc;
        }
        return alpha;
    }

    private static int search(Position p, int depth, int alpha, int beta) {
        if (depth <= 0) return quiesce(p, alpha, beta, 4);
        List<Move> ms = p.legal();
        if (ms.isEmpty()) return p.inCheck(p.white) ? -100_000 - depth : 0;
        order(ms, p);
        for (Move m : ms) {
            int sc = -search(p.apply(m), depth - 1, -beta, -alpha);
            if (sc >= beta) return beta;
            if (sc > alpha) alpha = sc;
        }
        return alpha;
    }

    /**
     * @param depth глубина поиска (полуходов)
     * @param noise случайная погрешность оценки в сотых пешки: 0 = играет чисто, большое = часто ошибается
     */
    public static Move best(Position p, int depth, int noise, Random rnd) {
        List<Move> ms = p.legal();
        if (ms.isEmpty()) return null;
        order(ms, p);
        Move best = null;
        int bestScore = Integer.MIN_VALUE, alpha = -INF;
        for (Move m : ms) {
            Position c = p.apply(m);
            int sc;
            if (noise > 0) sc = -search(c, depth - 1, -INF, INF) + rnd.nextInt(noise * 2 + 1) - noise;
            else sc = -search(c, depth - 1, -INF, -alpha);
            if (sc > bestScore) {
                bestScore = sc;
                best = m;
                if (noise == 0) alpha = Math.max(alpha, sc);
            }
        }
        return best;
    }
}
