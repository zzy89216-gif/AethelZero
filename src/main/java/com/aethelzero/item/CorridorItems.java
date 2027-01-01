// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.item;

// 双加载器共用的可玩物品逻辑：罗盘导航、神器冲刺、典籍回锚、护符被动与食物效果。
// 只引用 Mojang 类，不引用 Fabric/NeoForge，平台层只负责注册。

import com.aethelzero.config.AethelZeroConfig;
import com.aethelzero.data.AnchorState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class CorridorItems {
    private CorridorItems() {
    }

    public static final FoodProperties SPORE_BERRY_FOOD = new FoodProperties.Builder()
            .nutrition(5).saturationModifier(0.5f)
            .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 120, 0), 1.0f)
            .build();
    public static final FoodProperties REFRACTED_FRUIT_FOOD = new FoodProperties.Builder()
            .nutrition(6).saturationModifier(0.7f)
            .effect(() -> new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0), 1.0f)
            .build();
    public static final FoodProperties SAP_BOTTLE_FOOD = new FoodProperties.Builder()
            .nutrition(4).saturationModifier(0.6f)
            .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 0), 1.0f)
            .build();
    public static final FoodProperties CORRIDOR_STEW_FOOD = new FoodProperties.Builder()
            .nutrition(10).saturationModifier(0.9f)
            .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1), 1.0f)
            .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 0), 1.0f)
            .build();

    /** 护符在背包任意位置生效：清毒/凋零，裂谷深处给夜视。服务端每 tick 调用。 */
    public static void tickWard(ServerPlayer player, boolean hasWard) {
        if (!hasWard) return;
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        if (player.tickCount % 40 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
        }
    }

    /** 遗迹罗盘：报安全平台方位、距离与当前高度层，浮空世界不迷路。 */
    public static class RuinCompassItem extends Item {
        public RuinCompassItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
            double dx = 0.5 - player.getX();
            double dz = 2.5 - player.getZ();
            int distance = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
            String[] dirs = {"south", "southwest", "west", "northwest",
                    "north", "northeast", "east", "southeast"};
            int sector = (int) Math.floor(((Math.atan2(dx, dz) * 180.0 / Math.PI) + 360.0 + 22.5) / 45.0) % 8;
            int layer = player.getY() < 24 ? 0 : player.getY() < 92 ? 1
                    : player.getY() < 164 ? 2 : player.getY() < 236 ? 3 : 4;
            player.displayClientMessage(Component.translatable(
                    "message.aethelzero.compass",
                    Component.translatable("message.aethelzero.direction." + dirs[sector]),
                    distance,
                    Component.translatable("message.aethelzero.layer." + layer),
                    (int) player.getY()), true);
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.5f, 1.4f);
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }
    }

    /** 回廊神器：朝视线冲刺并重置摔落，跨岛与救命都用得上。 */
    public static class CorridorRelicItem extends Item {
        public CorridorRelicItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
            Vec3 look = player.getLookAngle();
            player.setDeltaMovement(look.x * 1.35, Math.max(0.42, look.y * 0.9 + 0.35), look.z * 1.35);
            player.hurtMarked = true;
            player.fallDistance = 0;
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        24, 0.35, 0.5, 0.35, 0.04);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS, 0.7f, 1.25f);
            player.getCooldowns().addCooldown(this, 100);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }
    }

    /** 回廊典籍：维度内右键回最近安全锚点；锚点失效回安全平台。通关后的快速旅行。 */
    public static class CorridorCodexItem extends Item {
        public CorridorCodexItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
            if (!(player instanceof ServerPlayer serverPlayer)
                    || !(level instanceof ServerLevel serverLevel)) {
                return InteractionResultHolder.pass(stack);
            }
            AnchorState state = AnchorState.get(serverPlayer.server);
            BlockPos anchor = state.anchor(player.getUUID());
            BlockPos dest = anchor != null ? anchor
                    : new BlockPos(0, AethelZeroConfig.platformY + 1, 2);
            serverLevel.sendParticles(ParticleTypes.PORTAL,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    32, 0.4, 0.7, 0.4, 0.08);
            serverPlayer.teleportTo(serverLevel, dest.getX() + 0.5, dest.getY(),
                    dest.getZ() + 0.5, player.getYRot(), player.getXRot());
            serverPlayer.setDeltaMovement(0, 0, 0);
            serverPlayer.fallDistance = 0;
            player.displayClientMessage(
                    Component.translatable("message.aethelzero.codex_return"), true);
            player.getCooldowns().addCooldown(this, 600);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }
    }
}
