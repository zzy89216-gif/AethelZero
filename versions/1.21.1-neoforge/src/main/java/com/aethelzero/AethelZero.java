// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero;

import com.aethelzero.config.AethelZeroConfig;
import com.aethelzero.data.AnchorState;
import com.aethelzero.entity.CorridorBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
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
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/** AethelZero NeoForge 1.21.1 移植：与 Fabric 主版本共享数据/资源与纯 Mojang 类，平台层在此。 */
@Mod(AethelZero.MOD_ID)
public class AethelZero {
    public static final String MOD_ID = "aethelzero";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION, id("aethelzero"));

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);

    private static DeferredBlock<Block> block(String name, Supplier<Block> supplier) {
        DeferredBlock<Block> block = BLOCKS.register(name, supplier);
        ITEMS.registerSimpleBlockItem(name, block);
        return block;
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static final DeferredBlock<Block> QUIET_STONE = block("quiet_stone", () -> new Block(BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> STILL_WOOD_LOG = block("still_wood_log", () -> new Block(BlockBehaviour.Properties.of().strength(2.0f)));
    public static final DeferredBlock<Block> CORRIDOR_ALTAR = block("corridor_altar", () -> new AltarBlock());
    public static final DeferredBlock<Block> QUIET_STONE_BRICKS = block("quiet_stone_bricks", () -> new Block(BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> STILL_WOOD_PLANKS = block("still_wood_planks", () -> new Block(BlockBehaviour.Properties.of().strength(2.0f)));
    public static final DeferredBlock<Block> RUSTED_COPPER_BLOCK = block("rusted_copper_block", () -> new Block(BlockBehaviour.Properties.of().strength(3.0f, 6.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> GLOW_CRYSTAL_BLOCK = block("glow_crystal_block", () -> new Block(BlockBehaviour.Properties.of().strength(1.5f).lightLevel(state -> 12)));
    public static final DeferredBlock<Block> AETHEL_ALLOY_BLOCK = block("aethel_alloy_block", () -> new Block(BlockBehaviour.Properties.of().strength(5.0f, 12.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> QUIET_STONE_STAIRS = block("quiet_stone_stairs", () -> new StairBlock(QUIET_STONE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE.get())));
    public static final DeferredBlock<Block> QUIET_STONE_SLAB = block("quiet_stone_slab", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE.get())));
    public static final DeferredBlock<Block> QUIET_STONE_WALL = block("quiet_stone_wall", () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE.get())));
    public static final DeferredBlock<Block> QUIET_STONE_BRICK_STAIRS = block("quiet_stone_brick_stairs", () -> new StairBlock(QUIET_STONE_BRICKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS.get())));
    public static final DeferredBlock<Block> QUIET_STONE_BRICK_SLAB = block("quiet_stone_brick_slab", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS.get())));
    public static final DeferredBlock<Block> QUIET_STONE_BRICK_WALL = block("quiet_stone_brick_wall", () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS.get())));
    public static final DeferredBlock<Block> QUIET_STONE_BUTTON = block("quiet_stone_button",
            () -> new ButtonBlock(BlockSetType.STONE, 20, BlockBehaviour.Properties.ofFullCopy(QUIET_STONE.get()).noCollission()));
    public static final DeferredBlock<Block> QUIET_STONE_PRESSURE_PLATE = block("quiet_stone_pressure_plate",
            () -> new PressurePlateBlock(BlockSetType.STONE, BlockBehaviour.Properties.ofFullCopy(QUIET_STONE.get()).noCollission()));
    public static final DeferredBlock<Block> STRIPPED_STILL_WOOD_LOG = block("stripped_still_wood_log",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_LOG.get())));
    public static final DeferredBlock<Block> STILL_WOOD_STAIRS = block("still_wood_stairs", () -> new StairBlock(STILL_WOOD_PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS.get())));
    public static final DeferredBlock<Block> STILL_WOOD_SLAB = block("still_wood_slab", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS.get())));
    public static final DeferredBlock<Block> STILL_WOOD_FENCE = block("still_wood_fence", () -> new FenceBlock(BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS.get())));
    public static final DeferredBlock<Block> STILL_WOOD_FENCE_GATE = block("still_wood_fence_gate",
            () -> new FenceGateBlock(WoodType.OAK, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS.get())));
    public static final DeferredBlock<Block> STILL_WOOD_DOOR = block("still_wood_door",
            () -> new DoorBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS.get()).noOcclusion()));
    public static final DeferredBlock<Block> STILL_WOOD_TRAPDOOR = block("still_wood_trapdoor",
            () -> new TrapDoorBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS.get()).noOcclusion()));
    public static final DeferredBlock<Block> STILL_WOOD_BUTTON = block("still_wood_button",
            () -> new ButtonBlock(BlockSetType.OAK, 30, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS.get()).noCollission()));
    public static final DeferredBlock<Block> STILL_WOOD_PRESSURE_PLATE = block("still_wood_pressure_plate",
            () -> new PressurePlateBlock(BlockSetType.OAK, BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS.get()).noCollission()));
    public static final DeferredItem<Item> RUIN_COMPASS = ITEMS.register("ruin_compass", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RUSTED_KEY = ITEMS.register("rusted_key", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RESONANCE_CORE = ITEMS.register("resonance_core", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> AETHEL_ALLOY_INGOT = ITEMS.register("aethel_alloy_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CHRONO_CORE = ITEMS.register("chrono_core", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CORRIDOR_RELIC = ITEMS.register("corridor_relic", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SPORE_WARD = ITEMS.register("spore_ward", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> QUIET_STONE_PICKAXE = ITEMS.register("quiet_stone_pickaxe",
            () -> new PickaxeItem(Tiers.STONE, new Item.Properties().attributes(
                    PickaxeItem.createAttributes(Tiers.STONE, 1.0f, -2.8f))));

    public static final DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> MECHANICAL_SENTRY = boss("mechanical_sentry");
    public static final DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> SPOREGLOW_ALTAR = boss("sporeglow_altar");
    public static final DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> CORRIDOR_SOVEREIGN = boss("corridor_sovereign");

    private static DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> boss(String name) {
        DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> type = ENTITIES.register(name,
                () -> EntityType.Builder.of(CorridorBoss::new, MobCategory.MONSTER)
                        .sized(1.2f, 2.6f).clientTrackingRange(10).build(name));
        ITEMS.register(name + "_spawn_egg",
                () -> new SpawnEggItem(type.get(), 0x6a5acd, 0x2e8b57, new Item.Properties()));
        return type;
    }

    static int platformY() {
        return AethelZeroConfig.platformY;
    }

    static BlockPos landing() {
        return new BlockPos(0, platformY() + 1, 2);
    }

    public AethelZero(IEventBus modBus) {
        AethelZeroConfig.load(FMLPaths.CONFIGDIR.get());
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MECHANICAL_SENTRY.get(), CorridorBoss.createAttributes(200, 8, 0.30).build());
            event.put(SPOREGLOW_ALTAR.get(), CorridorBoss.createAttributes(320, 11, 0.32).build());
            event.put(CORRIDOR_SOVEREIGN.get(), CorridorBoss.createAttributes(500, 15, 0.34).build());
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                for (DeferredBlock<Block> block : new DeferredBlock[]{QUIET_STONE, STILL_WOOD_LOG, CORRIDOR_ALTAR, QUIET_STONE_BRICKS, STILL_WOOD_PLANKS, RUSTED_COPPER_BLOCK, GLOW_CRYSTAL_BLOCK, AETHEL_ALLOY_BLOCK, QUIET_STONE_STAIRS, QUIET_STONE_SLAB, QUIET_STONE_WALL, QUIET_STONE_BRICK_STAIRS, QUIET_STONE_BRICK_SLAB, QUIET_STONE_BRICK_WALL, QUIET_STONE_BUTTON, QUIET_STONE_PRESSURE_PLATE, STRIPPED_STILL_WOOD_LOG, STILL_WOOD_STAIRS, STILL_WOOD_SLAB, STILL_WOOD_FENCE, STILL_WOOD_FENCE_GATE, STILL_WOOD_DOOR, STILL_WOOD_TRAPDOOR, STILL_WOOD_BUTTON, STILL_WOOD_PRESSURE_PLATE}) {
                    event.accept(block.get());
                }
            } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(QUIET_STONE_PICKAXE.get());
                event.accept(RUIN_COMPASS.get());
                event.accept(SPORE_WARD.get());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        for (String modId : new String[]{"sodium", "iris", "xaerominimap", "xaeroworldmap",
                "journeymap", "jei", "create", "curios", "mekanism", "ae2"}) {
            if (ModList.get().isLoaded(modId)) LOGGER.info("AethelZero 可选兼容在场: {}", modId);
        }
        LOGGER.info("AethelZero NeoForge loaded");
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.level().dimension().equals(DIMENSION)) continue;
            if (!player.onGround() && player.getDeltaMovement().y < -0.5) {
                player.setDeltaMovement(player.getDeltaMovement()
                        .multiply(1.0, AethelZeroConfig.slowFallFactor, 1.0));
                player.fallDistance *= AethelZeroConfig.fallDistanceFactor;
            }
            AnchorState state = AnchorState.get(server);
            if (player.onGround() && player.getY() >= 0) {
                state.setAnchor(player.getUUID(), player.blockPosition());
            }
            if (player.getY() < AethelZeroConfig.voidReturnY) {
                ServerLevel level = server.getLevel(DIMENSION);
                if (level == null) continue;
                BlockPos anchor = state.anchor(player.getUUID());
                boolean useAnchor = anchor != null && isSafeStand(level, anchor);
                BlockPos dest = useAnchor ? anchor : landing();
                if (!useAnchor) ensurePlatform(level, state);
                player.teleportTo(level, dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5,
                        player.getYRot(), player.getXRot());
                player.setDeltaMovement(0, 0, 0);
                player.fallDistance = 0;
            }
        }
    }

    private static boolean isSafeStand(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    private static void place(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** 与 Fabric 版相同：安全平台 + 测试遗迹只生成一次，之后只补落点支撑。 */
    static void ensurePlatform(ServerLevel level, AnchorState state) {
        if (!state.platformBuilt()) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                    boolean border = Math.abs(x) == 3 || Math.abs(z) == 3;
                    place(level, x, platformY(), z, corner ? GLOW_CRYSTAL_BLOCK.get()
                            : border ? STILL_WOOD_PLANKS.get() : QUIET_STONE_BRICKS.get());
                    for (int y = platformY() + 1; y <= platformY() + 3; y++) {
                        place(level, x, y, z, Blocks.AIR);
                    }
                }
            }
            place(level, 0, platformY(), 0, CORRIDOR_ALTAR.get());
            state.setPlatformBuilt();
        } else if (!isSafeStand(level, landing())) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    if (level.getBlockState(new BlockPos(x, platformY(), z)).isAir()) {
                        place(level, x, platformY(), z, QUIET_STONE_BRICKS.get());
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

    private static void buildTestRuin(ServerLevel level) {
        for (int x = 4; x <= 5; x++) place(level, x, platformY(), 0, STILL_WOOD_PLANKS.get());
        for (int x = 6; x <= 10; x++) {
            for (int z = -2; z <= 2; z++) {
                place(level, x, platformY(), z, QUIET_STONE_BRICKS.get());
                for (int y = platformY() + 1; y <= platformY() + 3; y++) {
                    place(level, x, y, z, Blocks.AIR);
                }
                if (x == 6 || x == 10 || z == -2 || z == 2) {
                    place(level, x, platformY() + 4, z, STILL_WOOD_PLANKS.get());
                }
            }
        }
        for (int x : new int[]{6, 10}) {
            for (int z : new int[]{-2, 2}) {
                for (int y = platformY() + 1; y <= platformY() + 3; y++) {
                    place(level, x, y, z, STILL_WOOD_LOG.get());
                }
            }
        }
        place(level, 8, platformY() + 4, 0, GLOW_CRYSTAL_BLOCK.get());
        BlockPos chestPos = new BlockPos(8, platformY() + 1, 0);
        place(level, chestPos.getX(), chestPos.getY(), chestPos.getZ(), Blocks.CHEST);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(13, new ItemStack(RUIN_COMPASS.get()));
            chest.setItem(14, new ItemStack(QUIET_STONE.get(), 8));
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
