package com.magnuschess;

import com.magnuschess.entity.MagnusSpawner;
import com.magnuschess.entity.ModEntities;
import com.magnuschess.game.ChessManager;
import com.magnuschess.item.ModItems;
import net.fabricmc.api.ModInitializer;

public class MagnusChess implements ModInitializer {
    public static final String MOD_ID = "magnuschess";

    @Override
    public void onInitialize() {
        ModItems.init();
        ModEntities.init();
        MagnusSpawner.init();
        ChessManager.init();
    }
}
