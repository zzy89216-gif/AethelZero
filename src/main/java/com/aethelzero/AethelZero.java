// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** AethelZero（断界回廊）M1 垂直切片：维度入口、T1 建材/工具、虚空折返最小实现。 */
public class AethelZero implements ModInitializer {
    public static final String MOD_ID = "aethelzero";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION, id("aethelzero"));

    public static final Block QUIET_STONE = registerBlock("quiet_stone",
            new Block(BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops()));
    public static final Block STILL_WOOD_LOG = registerBlock("still_wood_log",
            new Block(BlockBehaviour.Properties.of().strength(2.0f)));
    public static final Block CORRIDOR_ALTAR = registerBlock("corridor_altar", new AltarBlock());
    public static final Item QUIET_STONE_PICKAXE = registerItem("quiet_stone_pickaxe",
            new PickaxeItem(Tiers.STONE, new Item.Properties().attributes(
                    PickaxeItem.createAttributes(Tiers.STONE, 1.0f, -2.8f))));

    private static final Map<UUID, BlockPos> SAFE_ANCHORS = new HashMap<>();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static Block registerBlock(String name, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, id(name), block);
        Registry.register(BuiltInRegistries.ITEM, id(name),
                new BlockItem(block, new Item.Properties()));
        return block;
    }

    private static Item registerItem(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(name), item);
    }

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> {
            entries.accept(QUIET_STONE);
            entries.accept(STILL_WOOD_LOG);
            entries.accept(CORRIDOR_ALTAR);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(QUIET_STONE_PICKAXE));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.level().dimension().equals(DIMENSION)) continue;
                if (player.onGround() && player.getY() >= 0) {
                    SAFE_ANCHORS.put(player.getUUID(), player.blockPosition());
                }
                if (player.getY() < -16) {
                    BlockPos anchor = SAFE_ANCHORS.get(player.getUUID());
                    ServerLevel level = server.getLevel(DIMENSION);
                    if (level == null) continue;
                    if (anchor != null) {
                        player.teleportTo(level, anchor.getX() + 0.5, anchor.getY() + 1.0,
                                anchor.getZ() + 0.5, player.getYRot(), player.getXRot());
                    } else {
                        BlockPos spawn = server.overworld().getSharedSpawnPos();
                        player.teleportTo(server.overworld(), spawn.getX() + 0.5, spawn.getY() + 1.0,
                                spawn.getZ() + 0.5, player.getYRot(), player.getXRot());
                    }
                    player.fallDistance = 0;
                }
            }
        });
        LOGGER.info("AethelZero M1 skeleton loaded");
    }

    static class AltarBlock extends Block {
        AltarBlock() {
            super(BlockBehaviour.Properties.of().strength(3.0f, 9.0f).requiresCorrectToolForDrops());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            boolean inDimension = level.dimension().equals(DIMENSION);
            ServerLevel target = serverPlayer.server.getLevel(inDimension ? Level.OVERWORLD : DIMENSION);
            if (target == null) return InteractionResult.FAIL;
            if (inDimension) {
                BlockPos spawn = target.getSharedSpawnPos();
                serverPlayer.teleportTo(target, spawn.getX() + 0.5, spawn.getY() + 1.0,
                        spawn.getZ() + 0.5, serverPlayer.getYRot(), serverPlayer.getXRot());
            } else {
                // M1 落点：寂静石庭高度带的安全平台由后续结构生成补齐，先固定高空落点。
                serverPlayer.teleportTo(target, 0.5, 161.0, 0.5,
                        serverPlayer.getYRot(), serverPlayer.getXRot());
            }
            return InteractionResult.CONSUME;
        }
    }
}
