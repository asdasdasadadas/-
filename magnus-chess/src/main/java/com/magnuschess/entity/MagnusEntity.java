package com.magnuschess.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.world.World;

/** Магнус — шахматный мастер деревни. Стоит на месте, не меняет профессию, не умирает. */
public class MagnusEntity extends VillagerEntity {
    public MagnusEntity(EntityType<? extends VillagerEntity> type, World world) {
        super(type, world);
        this.setAiDisabled(true);
        this.setInvulnerable(true);
        this.setPersistent();
    }
}
