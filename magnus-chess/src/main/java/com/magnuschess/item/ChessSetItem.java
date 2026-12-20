package com.magnuschess.item;

import com.magnuschess.game.ChessManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;

/** ПКМ по земле: ставит 3D-доску и начинает партию с ближайшим (или выбранным) жителем. */
public class ChessSetItem extends Item {
    public ChessSetItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        if (ctx.getWorld() instanceof ServerWorld sw && ctx.getPlayer() instanceof ServerPlayerEntity sp) {
            ChessManager.start(sp, sw, ctx.getBlockPos());
        }
        return ActionResult.SUCCESS;
    }
}
