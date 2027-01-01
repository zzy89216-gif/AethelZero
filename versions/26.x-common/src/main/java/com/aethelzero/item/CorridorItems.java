// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.item;

// 双加载器共用的可玩物品逻辑：罗盘导航、神器冲刺、典籍回锚、护符被动与食物效果。
// 只引用 Mojang 类，不引用 Fabric/NeoForge，平台层只负责注册。

import com.aethelzero.config.AethelZeroConfig;
import com.aethelzero.data.AnchorState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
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
            .build();
    public static final FoodProperties REFRACTED_FRUIT_FOOD = new FoodProperties.Builder()
            .nutrition(6).saturationModifier(0.7f)
            .build();
    public static final FoodProperties SAP_BOTTLE_FOOD = new FoodProperties.Builder()
            .nutrition(4).saturationModifier(0.6f)
            .build();
    public static final FoodProperties CORRIDOR_STEW_FOOD = new FoodProperties.Builder()
            .nutrition(10).saturationModifier(0.9f)
            .build();

    public static final Consumable SPORE_BERRY_CONSUMABLE = Consumables.defaultFood()
            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0), 1.0f)).build();
    public static final Consumable REFRACTED_FRUIT_CONSUMABLE = Consumables.defaultFood()
            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0), 1.0f)).build();
    public static final Consumable SAP_BOTTLE_CONSUMABLE = Consumables.defaultFood()
            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.SPEED, 300, 0), 1.0f)).build();
    public static final Consumable CORRIDOR_STEW_CONSUMABLE = Consumables.defaultFood()
            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1), 1.0f))
            .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0), 1.0f)).build();

    /** 护符在背包任意位置生效：清毒/凋零，裂谷深处给夜视。服务端每 tick 调用。 */
    public static void tickWard(ServerPlayer player, boolean hasWard) {
        if (!hasWard) return;
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        if (player.tickCount % 40 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
        }
    }


    /** 死亡不掉的关键道具：推进道具、残页、典籍、神器、护符、罗盘。 */
    private static final Set<String> KEY_ITEMS = Set.of(
            "rusted_key", "resonance_core", "chrono_core", "corridor_relic",
            "corridor_codex", "codex_page_1", "codex_page_2", "codex_page_3",
            "codex_page_4", "codex_page_5", "ruin_compass", "spore_ward", "refracted_glider",
            "rusted_lift_hook");

    private static void overlay(ServerPlayer player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable(key, args));
    }

    /** 只认主世界/下界/末地/断界回廊四处锚点，其余维度不登记，免得传不回来。 */
    private static String dimensionId(ServerLevel level) {
        ResourceKey<Level> dimension = level.dimension();
        if (dimension.equals(Level.OVERWORLD)) return "minecraft:overworld";
        if (dimension.equals(Level.NETHER)) return "minecraft:the_nether";
        if (dimension.equals(Level.END)) return "minecraft:the_end";
        if (dimension.equals(ResourceKey.create(Registries.DIMENSION,
                Identifier.fromNamespaceAndPath("aethelzero", "aethelzero")))) {
            return "aethelzero:aethelzero";
        }
        return null;
    }

    private static ServerLevel levelFor(ServerPlayer player, String dimension) {
        var server = player.level().getServer();
        return switch (dimension) {
            case "minecraft:overworld" -> server.getLevel(Level.OVERWORLD);
            case "minecraft:the_nether" -> server.getLevel(Level.NETHER);
            case "minecraft:the_end" -> server.getLevel(Level.END);
            case "aethelzero:aethelzero" -> server.getLevel(ResourceKey.create(
                    Registries.DIMENSION, Identifier.fromNamespaceAndPath("aethelzero", "aethelzero")));
            default -> null;
        };
    }

    /** 传送到已登记锚点上方；锚点被挖掉就注销，被堵住就拒绝，不把人送进方块或虚空。 */
    private static boolean travelToNode(ServerPlayer player, AnchorState state, AnchorState.Node node) {
        ServerLevel target = levelFor(player, node.dimension());
        BlockPos pos = node.pos();
        if (target == null) {
            state.removeNode(player.getUUID(), node.dimension(), pos);
            overlay(player, "message.aethelzero.anchor_gone");
            return false;
        }
        // 快速旅行要落到远处，先加载目标区块再验锚点还在不在（同类传送方块的做法）。
        target.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        var blockId = BuiltInRegistries.BLOCK.getKey(target.getBlockState(pos).getBlock());
        if (!"aethelzero".equals(blockId.getNamespace()) || !"corridor_anchor".equals(blockId.getPath())) {
            state.removeNode(player.getUUID(), node.dimension(), pos);
            overlay(player, "message.aethelzero.anchor_gone");
            return false;
        }
        BlockPos stand = pos.above();
        if (!target.getBlockState(stand).getCollisionShape(target, stand).isEmpty()
                || !target.getBlockState(stand.above()).getCollisionShape(target, stand.above()).isEmpty()) {
            overlay(player, "message.aethelzero.anchor_blocked");
            return false;
        }
        if (player.level() instanceof ServerLevel from) {
            from.sendParticles(ParticleTypes.PORTAL,
                    player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.4, 0.7, 0.4, 0.08);
        }
        player.teleportTo(target, stand.getX() + 0.5, stand.getY(),
                stand.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), false);
        player.setDeltaMovement(0, 0, 0);
        player.fallDistance = 0;
        target.playSound(null, stand, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.1f);
        overlay(player, "message.aethelzero.anchor_travel", pos.getX(), pos.getY(), pos.getZ());
        return true;
    }

    /**
     * 回廊锚点（空手右键）：没登记就激活登记进自己的锚点网；已登记就传到网里下一个锚点，
     * 跨维度也行；潜行右键注销。锚点网按玩家存服务端，联机互不干扰。
     */
    public static void useAnchor(ServerPlayer player, ServerLevel level, BlockPos pos) {
        String dimension = dimensionId(level);
        if (dimension == null) {
            overlay(player, "message.aethelzero.anchor_unsupported");
            return;
        }
        AnchorState state = AnchorState.get(level.getServer());
        List<AnchorState.Node> nodes = state.nodes(player.getUUID());
        AnchorState.Node here = new AnchorState.Node(dimension, pos.immutable());
        if (player.isShiftKeyDown()) {
            if (state.removeNode(player.getUUID(), dimension, pos)) {
                overlay(player, "message.aethelzero.anchor_removed", nodes.size() - 1, AnchorState.MAX_NODES);
            } else {
                overlay(player, "message.aethelzero.anchor_not_registered");
            }
            return;
        }
        if (!nodes.contains(here)) {
            int result = state.registerNode(player.getUUID(), dimension, pos);
            if (result == -2) {
                overlay(player, "message.aethelzero.anchor_full", AnchorState.MAX_NODES);
            } else {
                level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.2f);
                overlay(player, "message.aethelzero.anchor_registered", result, AnchorState.MAX_NODES);
            }
            return;
        }
        if (nodes.size() < 2) {
            overlay(player, "message.aethelzero.anchor_only_one");
            return;
        }
        travelToNode(player, state, nodes.get((nodes.indexOf(here) + 1) % nodes.size()));
    }

    /** 死亡瞬间把关键道具收进服务端暂存，不随尸体掉落；普通装备照常掉。 */
    public static void stashKeyItems(ServerPlayer player) {
        List<String> kept = new ArrayList<>();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if ("aethelzero".equals(id.getNamespace()) && KEY_ITEMS.contains(id.getPath())) {
                for (int n = 0; n < stack.getCount(); n++) kept.add(id.getPath());
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
        if (!kept.isEmpty()) {
            AnchorState.get(player.level().getServer()).stashKeptItems(player.getUUID(), kept);
        }
    }

    /** 重生后（服务端 tick 里）把暂存的关键道具还给玩家；背包满了就掉在脚下。 */
    public static void restoreKeyItems(ServerPlayer player) {
        if (player.tickCount % 20 != 0 || player.getHealth() <= 0 || player.isDeadOrDying()) return;
        AnchorState state = AnchorState.get(player.level().getServer());
        if (!state.hasKeptItems(player.getUUID())) return;
        for (String path : state.takeKeptItems(player.getUUID())) {
            Item item = BuiltInRegistries.ITEM.getValue(
                    Identifier.fromNamespaceAndPath("aethelzero", path));
            if (item != null) {
                ItemStack stack = new ItemStack(item);
                if (!player.getInventory().add(stack)) {
                    player.level().addFreshEntity(new ItemEntity(
                            player.level(), player.getX(), player.getY(), player.getZ(), stack));
                }
            }
        }
        overlay(player, "message.aethelzero.kept_items_restored");
    }

    /** 遗迹罗盘：报安全平台方位、距离与当前高度层，浮空世界不迷路。 */
    public static class RuinCompassItem extends Item {
        public RuinCompassItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            double dx = 0.5 - player.getX();
            double dz = 2.5 - player.getZ();
            int distance = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
            String[] dirs = {"south", "southwest", "west", "northwest",
                    "north", "northeast", "east", "southeast"};
            int sector = (int) Math.floor(((Math.atan2(dx, dz) * 180.0 / Math.PI) + 360.0 + 22.5) / 45.0) % 8;
            int layer = player.getY() < 24 ? 0 : player.getY() < 92 ? 1
                    : player.getY() < 164 ? 2 : player.getY() < 236 ? 3 : 4;
            ((ServerPlayer) player).sendOverlayMessage(Component.translatable(
                    "message.aethelzero.compass",
                    Component.translatable("message.aethelzero.direction." + dirs[sector]),
                    distance,
                    Component.translatable("message.aethelzero.layer." + layer),
                    (int) player.getY()));
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.5f, 1.4f);
            player.getCooldowns().addCooldown(stack, 20);
            return InteractionResult.SUCCESS;
        }
    }

    /** 回廊神器：朝视线冲刺并重置摔落，跨岛与救命都用得上。 */
    public static class CorridorRelicItem extends Item {
        public CorridorRelicItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            Vec3 look = player.getLookAngle();
            player.setDeltaMovement(look.x * 1.35, Math.max(0.42, look.y * 0.9 + 0.35), look.z * 1.35);
            if (player instanceof ServerPlayer serverPlayer) serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(serverPlayer));
            player.fallDistance = 0;
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        24, 0.35, 0.5, 0.35, 0.04);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS, 0.7f, 1.25f);
            player.getCooldowns().addCooldown(stack, 100);
            return InteractionResult.SUCCESS;
        }
    }


    /** 折光滑翔翼（二章移动能力）：空中右键展开滑翔，缓降加朝视线水平推进；
     *  地面用只提示不进冷却。跨浮岛不用再等神器，摔落清零防落地暴毙。 */
    public static class RefractedGliderItem extends Item {
        public RefractedGliderItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (player.onGround() || player.isInWater()) {
                if (player instanceof ServerPlayer serverPlayer) {
                    overlay(serverPlayer, "message.aethelzero.glider_ground");
                }
                return InteractionResult.SUCCESS;
            }
            Vec3 look = player.getLookAngle();
            double horizontal = Math.sqrt(look.x * look.x + look.z * look.z);
            double scale = horizontal > 0.01 ? 1.05 / horizontal : 0.0;
            double vy = Math.min(0.22, Math.max(player.getDeltaMovement().y, -0.05) + look.y * 0.25);
            player.setDeltaMovement(look.x * scale, vy, look.z * scale);
            if (player instanceof ServerPlayer serverPlayer) serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(serverPlayer));
            player.fallDistance = 0;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0, true, false));
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        player.getX(), player.getY() + 0.6, player.getZ(),
                        20, 0.7, 0.15, 0.7, 0.02);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.6f, 1.1f);
            player.getCooldowns().addCooldown(stack, 70);
            return InteractionResult.SUCCESS;
        }
    }

    /** 锈蚀升降索（三章移动能力，巨构电梯的随身版）：右键向上弹射并缓降，
     *  爬巨构高墙、回浮岛上层不用搭柱子；摔落清零，冷却防连跳上天。 */
    public static class RustedLiftHookItem extends Item {
        public RustedLiftHookItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            Vec3 look = player.getLookAngle();
            player.setDeltaMovement(look.x * 0.45, 1.15, look.z * 0.45);
            if (player instanceof ServerPlayer serverPlayer) serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(serverPlayer));
            player.fallDistance = 0;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false));
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        player.getX(), player.getY() + 0.4, player.getZ(),
                        18, 0.3, 0.6, 0.3, 0.03);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.6f, 0.8f);
            player.getCooldowns().addCooldown(stack, 100);
            return InteractionResult.SUCCESS;
        }
    }

    /** 回廊典籍：优先走锚点网（同维度最近锚点，站在锚点旁则去下一个，跨维度也行）；
     *  没登记锚点时，维度内回最近安全锚点/安全平台，维度外提示先激活锚点。 */
    public static class CorridorCodexItem extends Item {
        public CorridorCodexItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!(player instanceof ServerPlayer serverPlayer)
                    || !(level instanceof ServerLevel serverLevel)) {
                return InteractionResult.PASS;
            }

            AnchorState state = AnchorState.get(serverLevel.getServer());
            List<AnchorState.Node> nodes = state.nodes(player.getUUID());
            if (!nodes.isEmpty()) {
                String dimension = dimensionId(serverLevel);
                AnchorState.Node target = null;
                for (AnchorState.Node node : nodes) {
                    BlockPos pos = node.pos();
                    if (node.dimension().equals(dimension)
                            && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 9.0) {
                        // 站在锚点旁用典籍：去网里下一个，和锚点方块右键一致。
                        target = nodes.size() > 1
                                ? nodes.get((nodes.indexOf(node) + 1) % nodes.size()) : node;
                        break;
                    }
                }
                if (target == null) {
                    double best = Double.MAX_VALUE;
                    for (AnchorState.Node node : nodes) {
                        if (!node.dimension().equals(dimension)) continue;
                        BlockPos pos = node.pos();
                        double dist = player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                        if (dist < best) {
                            best = dist;
                            target = node;
                        }
                    }
                }
                if (target == null) target = nodes.get(0);
                if (travelToNode(serverPlayer, state, target)) {
                    player.getCooldowns().addCooldown(stack, 200);
                }
                return InteractionResult.SUCCESS;
            }
            if (!"aethelzero:aethelzero".equals(dimensionId(serverLevel))) {
                overlay(serverPlayer, "message.aethelzero.codex_no_anchor");
                return InteractionResult.SUCCESS;
            }
            BlockPos anchor = state.anchor(player.getUUID());
            BlockPos dest = anchor != null ? anchor
                    : new BlockPos(0, AethelZeroConfig.platformY + 1, 2);
            serverLevel.sendParticles(ParticleTypes.PORTAL,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    32, 0.4, 0.7, 0.4, 0.08);
            serverPlayer.teleportTo(serverLevel, dest.getX() + 0.5, dest.getY(),
                    dest.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), false);
            serverPlayer.setDeltaMovement(0, 0, 0);
            serverPlayer.fallDistance = 0;
            overlay(serverPlayer, "message.aethelzero.codex_return");
            player.getCooldowns().addCooldown(stack, 200);
            return InteractionResult.SUCCESS;
        }
    }
}
