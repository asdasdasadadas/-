package com.magnuschess.client;

import com.magnuschess.MagnusChess;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.VillagerEntityRenderer;
import net.minecraft.client.render.entity.state.VillagerEntityRenderState;
import net.minecraft.util.Identifier;

/** Обычная модель жителя, но с текстурой Магнуса. */
public class MagnusRenderer extends VillagerEntityRenderer {
    private static final Identifier TEXTURE = Identifier.of(MagnusChess.MOD_ID, "textures/entity/magnus.png");

    public MagnusRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public Identifier getTexture(VillagerEntityRenderState state) {
        return TEXTURE;
    }
}
