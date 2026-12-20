package com.magnuschess.game;

import com.magnuschess.chess.Engine;
import com.magnuschess.chess.Move;
import com.magnuschess.chess.Position;
import com.magnuschess.entity.MagnusEntity;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Одна партия в мире. Доска 8x8 блоков, фигуры — 3D-модели из block_display, клетки — interaction-сущности.
 * Белые на южной стороне (большой Z), чёрные (житель) на северной.
 */
public final class ChessGame {
    private static final double[] BASE = {.15, 0, .15, .7, .15, .7};
    // части фигур: {dx, dy, dz, sx, sy, sz}; индекс = тип (P,N,B,R,Q,K)
    private static final double[][][] SHAPES = {
        {},
        {BASE, {.35, .15, .35, .3, .45, .3}, {.3, .6, .3, .4, .2, .4}},
        {BASE, {.3, .15, .3, .4, .55, .4}, {.35, .7, .1, .3, .3, .6}, {.35, 1.0, .3, .3, .15, .15}},
        {BASE, {.33, .15, .33, .34, .75, .34}, {.3, .9, .3, .4, .3, .4}, {.44, 1.2, .44, .12, .15, .12}},
        {BASE, {.28, .15, .28, .44, .7, .44}, {.2, .85, .2, .6, .15, .6},
            {.2, 1.0, .2, .15, .12, .15}, {.65, 1.0, .2, .15, .12, .15}, {.2, 1.0, .65, .15, .12, .15}, {.65, 1.0, .65, .15, .12, .15}},
        {BASE, {.3, .15, .3, .4, .95, .4}, {.2, 1.1, .2, .6, .15, .6}, {.4, 1.25, .4, .2, .2, .2}},
        {BASE, {.3, .15, .3, .4, 1.0, .4}, {.22, 1.15, .22, .56, .15, .56}, {.44, 1.3, .44, .12, .35, .12}, {.33, 1.45, .44, .34, .12, .12}},
    };

    public final int id;
    private final MinecraftServer server;
    private final ServerWorld world;
    private final int ox, oy, oz;
    private final UUID playerId, villagerId;
    private final boolean magnus, aiWasDisabled;
    private final String opponent;

    private Position pos = Position.start();
    private int selected = -1;
    private boolean thinking, over, ended;
    private int closeIn = -1;

    public ChessGame(int id, ServerWorld world, BlockPos origin, ServerPlayerEntity player, VillagerEntity villager) {
        this.id = id;
        this.world = world;
        this.server = world.getServer();
        this.ox = origin.getX();
        this.oy = origin.getY();
        this.oz = origin.getZ();
        this.playerId = player.getUuid();
        this.villagerId = villager.getUuid();
        this.magnus = villager instanceof MagnusEntity;
        this.aiWasDisabled = villager.isAiDisabled();
        this.opponent = magnus ? "Магнус" : "Житель";

        buildBoard();
        paintBoard();
        spawnInteractions();
        redraw();

        // житель садится напротив (чёрная сторона, лицом к югу), игрок — на белую сторону
        villager.setAiDisabled(true);
        int vx = ox + 3, vz = oz - 2;
        villager.refreshPositionAndAngles(vx + 0.5, world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, vx, vz), vz + 0.5, 0f, 0f);
        int px = ox + 3, pz = oz + 9;
        cmd(String.format(Locale.ROOT, "tp %s %d.5 %d %d.5 180 20", playerId, px,
                world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, px, pz), pz));
        actionbar("Партия с " + (magnus ? "Магнусом" : "жителем") + ". Вы — белые. ПКМ по фигуре, затем по клетке.");
    }

    // ---------- команды ----------
    private void cmd(String c) {
        ServerCommandSource src = server.getCommandSource().withWorld(world).withSilent();
        server.getCommandManager().executeWithPrefix(src, c);
    }

    private ServerPlayerEntity player() {
        return server.getPlayerManager().getPlayer(playerId);
    }

    private void actionbar(String s) {
        ServerPlayerEntity p = player();
        if (p != null) p.sendMessage(Text.literal(s), true);
    }

    private void chat(String s) {
        ServerPlayerEntity p = player();
        if (p != null) p.sendMessage(Text.literal(s), false);
    }

    // ---------- геометрия ----------
    private int sx(int sq) { return ox + (sq & 7); }
    private int sz(int sq) { return oz + (7 - (sq >> 3)); }

    private void buildBoard() {
        for (int sq = 0; sq < 64; sq++)
            for (int dy = 1; dy <= 4; dy++)
                world.setBlockState(new BlockPos(sx(sq), oy + dy, sz(sq)), Blocks.AIR.getDefaultState());
    }

    private void paintBoard() {
        Set<Integer> targets = new HashSet<>();
        if (selected >= 0) for (Move m : pos.legal()) if (m.from() == selected) targets.add(m.to());
        for (int sq = 0; sq < 64; sq++) {
            boolean light = (((sq & 7) + (sq >> 3)) & 1) == 1;
            Block b = sq == selected ? Blocks.YELLOW_CONCRETE
                    : targets.contains(sq) ? Blocks.LIME_CONCRETE
                    : light ? Blocks.SMOOTH_SANDSTONE : Blocks.BROWN_TERRACOTTA;
            world.setBlockState(new BlockPos(sx(sq), oy, sz(sq)), b.getDefaultState());
        }
    }

    private void spawnInteractions() {
        for (int sq = 0; sq < 64; sq++) {
            cmd(String.format(Locale.ROOT,
                    "summon minecraft:interaction %d.5 %d.0 %d.5 {width:0.98f,height:1.6f,response:1b,Tags:[\"mcchess\",\"mcg%d\",\"mcsq%d\"]}",
                    sx(sq), oy + 1, sz(sq), id, sq));
        }
    }

    private void redraw() {
        cmd("kill @e[type=minecraft:block_display,tag=mcg" + id + "]");
        for (int sq = 0; sq < 64; sq++) {
            int v = pos.b[sq];
            if (v == 0) continue;
            String block = v > 0 ? "minecraft:white_concrete" : "minecraft:black_concrete";
            for (double[] p : SHAPES[Math.abs(v)]) {
                cmd(String.format(Locale.ROOT,
                        "summon minecraft:block_display %d.0 %d.0 %d.0 {block_state:{Name:\"%s\"},"
                                + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                                + "translation:[%.3ff,%.3ff,%.3ff],scale:[%.3ff,%.3ff,%.3ff]},Tags:[\"mcchess\",\"mcg%d\"]}",
                        sx(sq), oy + 1, sz(sq), block, p[0], p[1], p[2], p[3], p[4], p[5], id));
            }
        }
    }

    // ---------- игра ----------
    public void onClick(ServerPlayerEntity p, int sq) {
        if (!p.getUuid().equals(playerId)) { p.sendMessage(Text.literal("Это чужая партия."), true); return; }
        if (thinking || over || ended) return;
        if (selected >= 0) {
            Move m = pos.find(selected, sq);
            if (m != null) {
                pos = pos.apply(m);
                selected = -1;
                paintBoard();
                redraw();
                updateStatus();
                if (!over) startAi();
                return;
            }
        }
        selected = pos.b[sq] > 0 ? sq : -1;
        paintBoard();
    }

    private void startAi() {
        thinking = true;
        actionbar(opponent + " думает...");
        Position snapshot = pos;
        int depth = magnus ? 4 : 1;
        int noise = magnus ? 0 : 220;
        CompletableFuture.supplyAsync(() -> Engine.best(snapshot, depth, noise, new Random()))
                .thenAccept(mv -> server.execute(() -> {
                    thinking = false;
                    if (ended || mv == null || pos != snapshot) return;
                    pos = pos.apply(mv);
                    paintBoard();
                    redraw();
                    updateStatus();
                }));
    }

    private void updateStatus() {
        switch (pos.status()) {
            case CHECKMATE -> {
                over = true; closeIn = 10;
                chat(pos.white ? "Мат! " + opponent + " победил." : "Мат! Вы победили " + (magnus ? "Магнуса!" : "жителя!"));
            }
            case STALEMATE -> { over = true; closeIn = 10; chat("Пат — ничья."); }
            default -> actionbar(pos.inCheck(pos.white) ? "Вам шах! Ваш ход." : "Ваш ход (белые)");
        }
    }

    /** Раз в секунду. true — партию пора закрыть. */
    public boolean tick() {
        if (closeIn > 0 && --closeIn == 0) return true;
        ServerPlayerEntity p = player();
        if (p == null || p.squaredDistanceTo(ox + 4, oy, oz + 4) > 48 * 48) return true;
        Entity v = world.getEntity(villagerId);
        return v == null || v.isRemoved();
    }

    public void end() {
        if (ended) return;
        ended = true;
        cmd("kill @e[tag=mcg" + id + "]");
        if (world.getEntity(villagerId) instanceof VillagerEntity v) v.setAiDisabled(aiWasDisabled);
    }
}
