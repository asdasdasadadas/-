package com.magnuschess.entity;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;

/**
 * Когда загружается житель из деревни и рядом (96 блоков) ещё нет Магнуса — создаём его.
 * Каждый житель проверяется один раз (тег), поэтому в деревне будет ровно один Магнус.
 */
public final class MagnusSpawner {
    private static final String TAG = "magnus_checked";
    private static final int RADIUS = 96;

    private MagnusSpawner() {}

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity.getType() != EntityType.VILLAGER) return;
            if (entity.getCommandTags().contains(TAG)) return;
            entity.addCommandTag(TAG);
            world.getServer().execute(() -> trySpawn(world, (VillagerEntity) entity));
        });
    }

    private static void trySpawn(ServerWorld world, VillagerEntity villager) {
        if (villager.isRemoved()) return;
        BlockPos base = villager.getBlockPos();
        if (!world.getStructureAccessor().getStructureContaining(base, StructureTags.VILLAGE).hasChildren()) return;

        Box area = new Box(base).expand(RADIUS);
        if (!world.getEntitiesByType(ModEntities.MAGNUS, area, e -> true).isEmpty()) return;

        MagnusEntity magnus = new MagnusEntity(ModEntities.MAGNUS, world);
        Random rnd = world.getRandom();
        double x = villager.getX(), y = villager.getY(), z = villager.getZ();
        for (int i = 0; i < 16; i++) {
            BlockPos p = base.add(rnd.nextInt(7) - 3, 0, rnd.nextInt(7) - 3);
            magnus.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, rnd.nextFloat() * 360f, 0f);
            if (world.isSpaceEmpty(magnus.getBoundingBox()) && !world.getBlockState(p.down()).isAir()) {
                x = p.getX() + 0.5; y = p.getY(); z = p.getZ() + 0.5;
                break;
            }
        }
        magnus.refreshPositionAndAngles(x, y, z, rnd.nextFloat() * 360f, 0f);
        magnus.setCustomName(Text.literal("Магнус"));
        magnus.setCustomNameVisible(true);
        magnus.addCommandTag(TAG);
        world.spawnEntity(magnus);
    }
}
