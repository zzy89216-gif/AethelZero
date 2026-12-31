// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero;

// 主入口：注册方块/物品/实体、祭坛传送、虚空折返与微重力。服务端逻辑在此，客户端渲染见 client 包。

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.aethelzero.config.AethelZeroConfig;
import com.aethelzero.compat.Compat;
import com.aethelzero.config.AethelZeroConfig;
import com.aethelzero.data.AnchorState;
import com.aethelzero.entity.CorridorBoss;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.SpawnEggItem;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
    public static final Block QUIET_STONE_BRICKS = registerBlock("quiet_stone_bricks",
            new Block(BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops()));
    public static final Block STILL_WOOD_PLANKS = registerBlock("still_wood_planks",
            new Block(BlockBehaviour.Properties.of().strength(2.0f)));
    public static final Block RUSTED_COPPER_BLOCK = registerBlock("rusted_copper_block",
            new Block(BlockBehaviour.Properties.of().strength(3.0f, 6.0f).requiresCorrectToolForDrops()));
    public static final Block GLOW_CRYSTAL_BLOCK = registerBlock("glow_crystal_block",
            new Block(BlockBehaviour.Properties.of().strength(1.5f).lightLevel(state -> 12)));
    public static final Block AETHEL_ALLOY_BLOCK = registerBlock("aethel_alloy_block",
            new Block(BlockBehaviour.Properties.of().strength(5.0f, 12.0f).requiresCorrectToolForDrops()));
    // 建材变种（原版互通）：静石/静石砖/苍木的楼梯、台阶、墙、栅栏、门等。
    public static final Block QUIET_STONE_STAIRS = registerBlock("quiet_stone_stairs",
            new StairBlock(QUIET_STONE.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE)));
    public static final Block QUIET_STONE_SLAB = registerBlock("quiet_stone_slab",
            new SlabBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE)));
    public static final Block QUIET_STONE_WALL = registerBlock("quiet_stone_wall",
            new WallBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE)));
    public static final Block QUIET_STONE_BRICK_STAIRS = registerBlock("quiet_stone_brick_stairs",
            new StairBlock(QUIET_STONE_BRICKS.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS)));
    public static final Block QUIET_STONE_BRICK_SLAB = registerBlock("quiet_stone_brick_slab",
            new SlabBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS)));
    public static final Block QUIET_STONE_BRICK_WALL = registerBlock("quiet_stone_brick_wall",
            new WallBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS)));
    public static final Block QUIET_STONE_BUTTON = registerBlock("quiet_stone_button",
            new ButtonBlock(BlockSetType.STONE, 20, BlockBehaviour.Properties.ofFullCopy(QUIET_STONE).noCollission()));
    public static final Block QUIET_STONE_PRESSURE_PLATE = registerBlock("quiet_stone_pressure_plate",
            new PressurePlateBlock(BlockSetType.STONE, BlockBehaviour.Properties.ofFullCopy(QUIET_STONE).noCollission()));
    public static final Block STRIPPED_STILL_WOOD_LOG = registerBlock("stripped_still_wood_log",
            new Block(BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_LOG)));
    public static final Block STILL_WOOD_STAIRS = registerBlock("still_wood_stairs",
            new StairBlock(STILL_WOOD_PLANKS.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS)));
    public static final Block STILL_WOOD_SLAB = registerBlock("still_wood_slab",
            new SlabBlock(BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS)));
    public static final Block STILL_WOOD_FENCE = registerBlock("still_wood_fence",
            new FenceBlock(BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS)));
    public static final Block STILL_WOOD_FENCE_GATE = registerBlock("still_wood_fence_gate",
            new FenceGateBlock(WoodType.OAK, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS)));
    public static final Block STILL_WOOD_DOOR = registerBlock("still_wood_door",
            new DoorBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS).noOcclusion()));
    public static final Block STILL_WOOD_TRAPDOOR = registerBlock("still_wood_trapdoor",
            new TrapDoorBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS).noOcclusion()));
    public static final Block STILL_WOOD_BUTTON = registerBlock("still_wood_button",
            new ButtonBlock(BlockSetType.OAK, 30, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS).noCollission()));
    public static final Block STILL_WOOD_PRESSURE_PLATE = registerBlock("still_wood_pressure_plate",
            new PressurePlateBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS).noCollission()));
    public static final Item RUIN_COMPASS = registerItem("ruin_compass", new Item(new Item.Properties().stacksTo(1)));
    public static final Item RUSTED_KEY = registerItem("rusted_key", new Item(new Item.Properties().stacksTo(1)));
    public static final Item RESONANCE_CORE = registerItem("resonance_core", new Item(new Item.Properties().stacksTo(1)));
    public static final Item AETHEL_ALLOY_INGOT = registerItem("aethel_alloy_ingot", new Item(new Item.Properties()));
    public static final Item CHRONO_CORE = registerItem("chrono_core", new Item(new Item.Properties().stacksTo(1)));
    public static final Item CORRIDOR_RELIC = registerItem("corridor_relic", new Item(new Item.Properties().stacksTo(1)));
    public static final Item SPORE_WARD = registerItem("spore_ward", new Item(new Item.Properties().stacksTo(1)));
    public static final Item QUIET_STONE_PICKAXE = registerItem("quiet_stone_pickaxe",
            new PickaxeItem(Tiers.STONE, new Item.Properties().attributes(
                    PickaxeItem.createAttributes(Tiers.STONE, 1.0f, -2.8f))));

    public static final EntityType<CorridorBoss> MECHANICAL_SENTRY = registerBoss("mechanical_sentry", 200, 8, 0.30);
    public static final EntityType<CorridorBoss> SPOREGLOW_ALTAR = registerBoss("sporeglow_altar", 320, 11, 0.32);
    public static final EntityType<CorridorBoss> CORRIDOR_SOVEREIGN = registerBoss("corridor_sovereign", 500, 15, 0.34);

    private static EntityType<CorridorBoss> registerBoss(String name, double health, double damage, double speed) {
        EntityType<CorridorBoss> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id(name),
                EntityType.Builder.of(CorridorBoss::new, MobCategory.MONSTER)
                        .sized(1.2f, 2.6f).clientTrackingRange(10).build(name));
        FabricDefaultAttributeRegistry.register(type, CorridorBoss.createAttributes(health, damage, speed));
        Registry.register(BuiltInRegistries.ITEM, id(name + "_spawn_egg"),
                new SpawnEggItem(type, 0x6a5acd, 0x2e8b57, new Item.Properties()));
        return type;
    }

    /** 安全平台地板高度（寂静石庭高度带，可配置），落点在其上方一格。 */
    static int platformY() {
        return AethelZeroConfig.platformY;
    }

    static BlockPos landing() {
        return new BlockPos(0, platformY() + 1, 2);
    }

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
        AethelZeroConfig.load();
        AethelZeroConfig.load(FabricLoader.getInstance().getConfigDir());
        Compat.logDetected();
        // 苍木与原版木材同等作燃料。
        for (Block wood : new Block[]{STILL_WOOD_LOG, STRIPPED_STILL_WOOD_LOG, STILL_WOOD_PLANKS,
                STILL_WOOD_STAIRS, STILL_WOOD_SLAB, STILL_WOOD_FENCE, STILL_WOOD_FENCE_GATE,
                STILL_WOOD_TRAPDOOR, STILL_WOOD_BUTTON, STILL_WOOD_PRESSURE_PLATE}) {
            FuelRegistry.INSTANCE.add(wood, 300);
        }
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> {
            entries.accept(QUIET_STONE);
            entries.accept(STILL_WOOD_LOG);
            entries.accept(CORRIDOR_ALTAR);
            entries.accept(QUIET_STONE_BRICKS); entries.accept(STILL_WOOD_PLANKS);
            entries.accept(RUSTED_COPPER_BLOCK); entries.accept(GLOW_CRYSTAL_BLOCK);
            entries.accept(AETHEL_ALLOY_BLOCK);
            entries.accept(QUIET_STONE_STAIRS); entries.accept(QUIET_STONE_SLAB); entries.accept(QUIET_STONE_WALL);
            entries.accept(QUIET_STONE_BRICK_STAIRS); entries.accept(QUIET_STONE_BRICK_SLAB);
            entries.accept(QUIET_STONE_BRICK_WALL); entries.accept(QUIET_STONE_BUTTON);
            entries.accept(QUIET_STONE_PRESSURE_PLATE); entries.accept(STRIPPED_STILL_WOOD_LOG);
            entries.accept(STILL_WOOD_STAIRS); entries.accept(STILL_WOOD_SLAB); entries.accept(STILL_WOOD_FENCE);
            entries.accept(STILL_WOOD_FENCE_GATE); entries.accept(STILL_WOOD_DOOR); entries.accept(STILL_WOOD_TRAPDOOR);
            entries.accept(STILL_WOOD_BUTTON); entries.accept(STILL_WOOD_PRESSURE_PLATE);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> { entries.accept(QUIET_STONE_PICKAXE); entries.accept(RUIN_COMPASS); entries.accept(SPORE_WARD); });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.level().dimension().equals(DIMENSION)) continue;
                // 维度规则：微重力缓降（摔落伤害减半靠 fallDistance 折算），孢光护符免减益占位
                if (!player.onGround() && player.getDeltaMovement().y < -0.5) {
                    player.setDeltaMovement(player.getDeltaMovement().multiply(1.0, AethelZeroConfig.slowFallFactor, 1.0));
                    player.fallDistance *= AethelZeroConfig.fallDistanceFactor;
                }
                AnchorState anchorState = AnchorState.get(server);
                if (player.onGround() && player.getY() >= 0) {
                    anchorState.setAnchor(player.getUUID(), player.blockPosition());
                }
                if (player.getY() < AethelZeroConfig.voidReturnY) {
                    ServerLevel level = server.getLevel(DIMENSION);
                    if (level == null) continue;
                    BlockPos anchor = anchorState.anchor(player.getUUID());
                    // 锚点已被挖掉/堵住就回安全平台，不把人送进虚空或方块里。
                    boolean useAnchor = anchor != null && isSafeStand(level, anchor);
                    BlockPos dest = useAnchor ? anchor : landing();
                    if (!useAnchor) ensurePlatform(level, anchorState);
                    player.teleportTo(level, dest.getX() + 0.5, dest.getY(),
                            dest.getZ() + 0.5, player.getYRot(), player.getXRot());
                    player.setDeltaMovement(0, 0, 0);
                    player.fallDistance = 0;
                }
            }
        });
        LOGGER.info("AethelZero M1 skeleton loaded");
    }

    /** 脚下有支撑、头脚两格无碰撞才算能站。 */
    private static boolean isSafeStand(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    private static void place(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_ALL);
    }

    /**
     * 安全平台 + 测试遗迹只生成一次（标记持久化，玩家拆掉不重刷）；
     * 之后每次进维度只检查落点支撑，缺了补地板、清落点两格，防坠落窒息。
     */
    static void ensurePlatform(ServerLevel level, AnchorState state) {
        if (!state.platformBuilt()) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                    boolean border = Math.abs(x) == 3 || Math.abs(z) == 3;
                    place(level, x, platformY(), z,
                            corner ? GLOW_CRYSTAL_BLOCK : border ? STILL_WOOD_PLANKS : QUIET_STONE_BRICKS);
                    for (int y = platformY() + 1; y <= platformY() + 3; y++) {
                        place(level, x, y, z, Blocks.AIR);
                    }
                }
            }
            place(level, 0, platformY(), 0, CORRIDOR_ALTAR);
            state.setPlatformBuilt();
        } else if (!isSafeStand(level, landing())) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    BlockPos floor = new BlockPos(x, platformY(), z);
                    if (level.getBlockState(floor).isAir()) {
                        place(level, x, platformY(), z, QUIET_STONE_BRICKS);
                    }
                }
            }
            place(level, landing().getX(), landing().getY(), landing().getZ(), Blocks.AIR);
            place(level, landing().getX(), landing().getY() + 1, landing().getZ(), Blocks.AIR);
        }
        if (AethelZeroConfig.testRuin && !state.ruinBuilt()) {
            buildTestRuin(level);
            state.setRuinBuilt();
        }
    }

    /** 代码生成的测试遗迹：平台东侧小石亭 + 桥 + 战利品箱，非世界生成结构、不随新区块刷。 */
    private static void buildTestRuin(ServerLevel level) {
        for (int x = 4; x <= 5; x++) place(level, x, platformY(), 0, STILL_WOOD_PLANKS);
        for (int x = 6; x <= 10; x++) {
            for (int z = -2; z <= 2; z++) {
                place(level, x, platformY(), z, QUIET_STONE_BRICKS);
                for (int y = platformY() + 1; y <= platformY() + 3; y++) {
                    place(level, x, y, z, Blocks.AIR);
                }
                boolean edge = x == 6 || x == 10 || z == -2 || z == 2;
                if (edge) place(level, x, platformY() + 4, z, STILL_WOOD_PLANKS);
            }
        }
        for (int x : new int[]{6, 10}) {
            for (int z : new int[]{-2, 2}) {
                for (int y = platformY() + 1; y <= platformY() + 3; y++) {
                    place(level, x, y, z, STILL_WOOD_LOG);
                }
            }
        }
        place(level, 8, platformY() + 4, 0, GLOW_CRYSTAL_BLOCK);
        BlockPos chestPos = new BlockPos(8, platformY() + 1, 0);
        place(level, chestPos.getX(), chestPos.getY(), chestPos.getZ(), Blocks.CHEST);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(13, new ItemStack(RUIN_COMPASS));
            chest.setItem(14, new ItemStack(QUIET_STONE, 8));
        }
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
                // 进维度前强制保证安全平台存在，落点不窒息、不坠落；首次进入记锚点。
                AnchorState anchorState = AnchorState.get(serverPlayer.server);
                ensurePlatform(target, anchorState);
                if (anchorState.markEntered(serverPlayer.getUUID())) {
                    anchorState.setAnchor(serverPlayer.getUUID(), landing());
                }
                serverPlayer.teleportTo(target, landing().getX() + 0.5, landing().getY(),
                        landing().getZ() + 0.5, serverPlayer.getYRot(), serverPlayer.getXRot());
                serverPlayer.setDeltaMovement(0, 0, 0);
                serverPlayer.fallDistance = 0;
            }
            return InteractionResult.CONSUME;
        }
    }
}
