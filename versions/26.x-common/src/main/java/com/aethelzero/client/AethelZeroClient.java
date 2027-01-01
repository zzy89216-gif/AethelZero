// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.client;

// 客户端入口：只做渲染注册，严禁服务端引用本包。

import com.aethelzero.AethelZero;
import com.aethelzero.entity.CorridorBoss;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

public class AethelZeroClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        register(AethelZero.MECHANICAL_SENTRY, "textures/entity/mechanical_sentry.png");
        register(AethelZero.SPOREGLOW_ALTAR, "textures/entity/sporeglow_altar.png");
        register(AethelZero.CORRIDOR_SOVEREIGN, "textures/entity/corridor_sovereign.png");
        register(AethelZero.STILLWOOD_ANCIENT, "textures/entity/stillwood_ancient.png");
        register(AethelZero.REFRACT_WARDEN, "textures/entity/refract_warden.png");
    }

    private void register(EntityType<CorridorBoss> type, String texture) {
        EntityRendererRegistry.register(type, context -> new BossRenderer(context, texture));
    }

    static class BossRenderer extends LivingEntityRenderer<CorridorBoss, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
        private final Identifier texture;

        BossRenderer(EntityRendererProvider.Context context, String texture) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.6f);
            this.texture = AethelZero.id(texture);
        }

        @Override
        public HumanoidRenderState createRenderState() {
            return new HumanoidRenderState();
        }

        @Override
        public Identifier getTextureLocation(HumanoidRenderState state) {
            return texture;
        }
    }
}
