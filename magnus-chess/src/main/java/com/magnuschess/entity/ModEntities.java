package com.magnuschess.entity;

import com.magnuschess.MagnusChess;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModEntities {
    public static final RegistryKey<EntityType<?>> MAGNUS_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(MagnusChess.MOD_ID, "magnus"));

    public static final EntityType<MagnusEntity> MAGNUS = Registry.register(
            Registries.ENTITY_TYPE, MAGNUS_KEY,
            EntityType.Builder.create(MagnusEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6f, 1.95f).eyeHeight(1.62f).maxTrackingRange(10)
                    .build(MAGNUS_KEY));

    public static void init() {
        FabricDefaultAttributeRegistry.register(MAGNUS, VillagerEntity.createVillagerAttributes());
    }
}
