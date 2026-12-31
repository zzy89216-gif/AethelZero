// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.client;

import com.aethelzero.AethelZero;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class AethelZeroClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        register(AethelZero.MECHANICAL_SENTRY, "textures/entity/mechanical_sentry.png");
        register(AethelZero.SPOREGLOW_ALTAR, "textures/entity/sporeglow_altar.png");
        register(AethelZero.CORRIDOR_SOVEREIGN, "textures/entity/corridor_sovereign.png");
    }

    private void register(net.minecraft.world.entity.EntityType<com.aethelzero.entity.CorridorBoss> type, String texture) {
        EntityRendererRegistry.register(type, context -> new HumanoidMobRenderer<>(
                context, new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6f) {
            @Override
            public ResourceLocation getTextureLocation(com.aethelzero.entity.CorridorBoss entity) {
                return AethelZero.id(texture);
            }
        });
    }
}
