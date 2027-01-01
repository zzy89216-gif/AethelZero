// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.neoforge;

import com.aethelzero.AethelZero;
import com.aethelzero.entity.CorridorBoss;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** NeoForge 客户端：Boss 渲染器注册（与 Fabric 版同一模型/贴图）。 */
@EventBusSubscriber(modid = AethelZero.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class AethelZeroClient {
    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AethelZero.MECHANICAL_SENTRY.get(),
                context -> new BossRenderer(context, "textures/entity/mechanical_sentry.png"));
        event.registerEntityRenderer(AethelZero.SPOREGLOW_ALTAR.get(),
                context -> new BossRenderer(context, "textures/entity/sporeglow_altar.png"));
        event.registerEntityRenderer(AethelZero.CORRIDOR_SOVEREIGN.get(),
                context -> new BossRenderer(context, "textures/entity/corridor_sovereign.png"));
        event.registerEntityRenderer(AethelZero.STILLWOOD_ANCIENT.get(),
                context -> new BossRenderer(context, "textures/entity/stillwood_ancient.png"));
        event.registerEntityRenderer(AethelZero.REFRACT_WARDEN.get(),
                context -> new BossRenderer(context, "textures/entity/refract_warden.png"));
    }

    static class BossRenderer extends LivingEntityRenderer<CorridorBoss, HumanoidModel<CorridorBoss>> {
        private final ResourceLocation texture;

        BossRenderer(EntityRendererProvider.Context context, String texture) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.6f);
            this.texture = AethelZero.id(texture);
        }

        @Override
        public ResourceLocation getTextureLocation(CorridorBoss entity) {
            return texture;
        }
    }
}
