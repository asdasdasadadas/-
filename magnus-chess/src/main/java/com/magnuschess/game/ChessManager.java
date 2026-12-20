package com.magnuschess.game;

import com.magnuschess.item.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ChessManager {
    private static final Map<Integer, ChessGame> GAMES = new HashMap<>();
    private static final Map<UUID, Integer> BY_PLAYER = new HashMap<>();
    private static final Map<UUID, UUID> PENDING = new HashMap<>();
    private static int nextId = 1, tickCounter = 0;

    private ChessManager() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter % 20 != 0) return;
            for (ChessGame g : new ArrayList<>(GAMES.values())) if (g.tick()) remove(g);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            // убрать остатки партий после падения/перезапуска
            for (ServerWorld w : server.getWorlds())
                server.getCommandManager().executeWithPrefix(server.getCommandSource().withWorld(w).withSilent(), "kill @e[tag=mcchess]");
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ChessGame g : new ArrayList<>(GAMES.values())) g.end();
            GAMES.clear();
            BY_PLAYER.clear();
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() || hand != Hand.MAIN_HAND || !(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;

            if (entity.getType() == EntityType.INTERACTION && entity.getCommandTags().contains("mcchess")) {
                int gid = -1, sq = -1;
                for (String t : entity.getCommandTags()) {
                    try {
                        if (t.startsWith("mcg")) gid = Integer.parseInt(t.substring(3));
                        else if (t.startsWith("mcsq")) sq = Integer.parseInt(t.substring(4));
                    } catch (NumberFormatException ignored) {}
                }
                ChessGame g = GAMES.get(gid);
                if (g == null) entity.discard();
                else if (sq >= 0) g.onClick(sp, sq);
                return ActionResult.SUCCESS;
            }

            if (entity instanceof VillagerEntity && sp.getMainHandStack().isOf(ModItems.CHESS_SET)) {
                PENDING.put(sp.getUuid(), entity.getUuid());
                sp.sendMessage(Text.literal("Житель согласен сыграть. Нажмите ПКМ шахматами по земле, где поставить доску (нужно место 8x8)."), true);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
    }

    public static void start(ServerPlayerEntity sp, ServerWorld world, BlockPos clicked) {
        Integer old = BY_PLAYER.get(sp.getUuid());
        if (old != null && GAMES.get(old) != null) remove(GAMES.get(old));

        VillagerEntity villager = null;
        UUID pending = PENDING.remove(sp.getUuid());
        if (pending != null && world.getEntity(pending) instanceof VillagerEntity v && v.isAlive()) villager = v;
        if (villager == null) {
            double best = Double.MAX_VALUE;
            for (VillagerEntity v : world.getEntitiesByClass(VillagerEntity.class, new Box(clicked).expand(32), e -> e.isAlive())) {
                double d = v.squaredDistanceTo(clicked.getX(), clicked.getY(), clicked.getZ());
                if (d < best) { best = d; villager = v; }
            }
        }
        if (villager == null) {
            sp.sendMessage(Text.literal("Рядом нет жителей (в радиусе 32 блоков)."), true);
            return;
        }
        BlockPos origin = new BlockPos(clicked.getX() - 3, clicked.getY() + 1, clicked.getZ() - 3);
        int id = nextId++;
        ChessGame g = new ChessGame(id, world, origin, sp, villager);
        GAMES.put(id, g);
        BY_PLAYER.put(sp.getUuid(), id);
    }

    private static void remove(ChessGame g) {
        g.end();
        GAMES.remove(g.id);
        BY_PLAYER.values().removeIf(i -> i == g.id);
    }
}
