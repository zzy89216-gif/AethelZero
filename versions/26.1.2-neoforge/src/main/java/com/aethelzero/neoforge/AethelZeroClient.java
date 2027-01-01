// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.neoforge;

// 客户端入口：只做渲染注册，严禁服务端引用本包。

import com.aethelzero.AethelZero;
import com.aethelzero.entity.CorridorBoss;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = AethelZero.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class AethelZeroClient {
    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        register(event, AethelZero.MECHANICAL_SENTRY.get(), "textures/entity/mechanical_sentry.png");
        register(event, AethelZero.SPOREGLOW_ALTAR.get(), "textures/entity/sporeglow_altar.png");
        register(event, AethelZero.CORRIDOR_SOVEREIGN.get(), "textures/entity/corridor_sovereign.png");
        register(event, AethelZero.STILLWOOD_ANCIENT.get(), "textures/entity/stillwood_ancient.png");
        register(event, AethelZero.REFRACT_WARDEN.get(), "textures/entity/refract_warden.png");
    }

    private static void register(EntityRenderersEvent.RegisterRenderers event, EntityType<CorridorBoss> type, String texture) {
        event.registerEntityRenderer(type, context -> new BossRenderer(context, texture));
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
