// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero;

import com.aethelzero.config.AethelZeroConfig;
import com.aethelzero.data.AnchorState;
import com.aethelzero.entity.CorridorBoss;
import com.aethelzero.item.CorridorItems;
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
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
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
    private static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);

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
    public static final DeferredBlock<Block> CORRIDOR_ANCHOR = block("corridor_anchor", () -> new AnchorBlock());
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
    public static final DeferredItem<Item> RUIN_COMPASS = ITEMS.register("ruin_compass", () -> new CorridorItems.RuinCompassItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RUSTED_KEY = ITEMS.register("rusted_key", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RESONANCE_CORE = ITEMS.register("resonance_core", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> AETHEL_ALLOY_INGOT = ITEMS.register("aethel_alloy_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CHRONO_CORE = ITEMS.register("chrono_core", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CORRIDOR_RELIC = ITEMS.register("corridor_relic", () -> new CorridorItems.CorridorRelicItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SPORE_WARD = ITEMS.register("spore_ward", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> REFRACTED_GLIDER = ITEMS.register("refracted_glider", () -> new CorridorItems.RefractedGliderItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<Item> RUSTED_LIFT_HOOK = ITEMS.register("rusted_lift_hook", () -> new CorridorItems.RustedLiftHookItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<Item> QUIET_STONE_PICKAXE = ITEMS.register("quiet_stone_pickaxe",
            () -> new PickaxeItem(Tiers.STONE, new Item.Properties().attributes(
                    PickaxeItem.createAttributes(Tiers.STONE, 1.0f, -2.8f))));

    // 0.4.0 内容扩充（与 Fabric 版同 ID 同数据）。
    public static final DeferredBlock<Block> POLISHED_QUIET_STONE = block("polished_quiet_stone", () -> new Block(BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> POLISHED_QUIET_STONE_STAIRS = block("polished_quiet_stone_stairs", () -> new StairBlock(POLISHED_QUIET_STONE.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(POLISHED_QUIET_STONE.get())));
    public static final DeferredBlock<Block> POLISHED_QUIET_STONE_SLAB = block("polished_quiet_stone_slab", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(POLISHED_QUIET_STONE.get())));
    public static final DeferredBlock<Block> POLISHED_QUIET_STONE_WALL = block("polished_quiet_stone_wall", () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(POLISHED_QUIET_STONE.get())));
    public static final DeferredBlock<Block> QUIET_STONE_TILES = block("quiet_stone_tiles", () -> new Block(BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> QUIET_STONE_TILE_STAIRS = block("quiet_stone_tile_stairs", () -> new StairBlock(QUIET_STONE_TILES.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_TILES.get())));
    public static final DeferredBlock<Block> QUIET_STONE_TILE_SLAB = block("quiet_stone_tile_slab", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_TILES.get())));
    public static final DeferredBlock<Block> QUIET_STONE_TILE_WALL = block("quiet_stone_tile_wall", () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_TILES.get())));
    public static final DeferredBlock<Block> CHISELED_QUIET_STONE = block("chiseled_quiet_stone", () -> new Block(BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> STILL_WOOD_WOOD = block("still_wood_wood", () -> new Block(BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_LOG.get())));
    public static final DeferredBlock<Block> STRIPPED_STILL_WOOD_WOOD = block("stripped_still_wood_wood", () -> new Block(BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_LOG.get())));
    public static final DeferredBlock<Block> GLOW_CRYSTAL_ORE = block("glow_crystal_ore", () -> new Block(BlockBehaviour.Properties.of().strength(3.0f, 3.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> RUSTED_COPPER_ORE = block("rusted_copper_ore", () -> new Block(BlockBehaviour.Properties.of().strength(3.0f, 3.0f).requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> SPORE_LANTERN = block("spore_lantern", () -> new Block(BlockBehaviour.Properties.of().strength(0.6f).lightLevel(state -> 14).noOcclusion()));
    public static final DeferredBlock<Block> REFRACTED_GLASS = block("refracted_glass", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)));
    public static final DeferredBlock<Block> CHRONO_BLOCK = block("chrono_block", () -> new Block(BlockBehaviour.Properties.of().strength(5.0f, 12.0f).requiresCorrectToolForDrops().lightLevel(state -> 7)));
    public static final DeferredItem<Item> QUIET_STONE_SHARD = ITEMS.register("quiet_stone_shard", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> GLOW_CRYSTAL = ITEMS.register("glow_crystal", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> RUSTED_COPPER_INGOT = ITEMS.register("rusted_copper_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> RUSTED_COPPER_NUGGET = ITEMS.register("rusted_copper_nugget", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> AETHEL_ALLOY_NUGGET = ITEMS.register("aethel_alloy_nugget", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> SPORE_CLUSTER = ITEMS.register("spore_cluster", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> REFRACTED_SHARD = ITEMS.register("refracted_shard", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CHRONO_SHARD = ITEMS.register("chrono_shard", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> STILLWOOD_SAP = ITEMS.register("stillwood_sap", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> QUIET_STONE_AXE = ITEMS.register("quiet_stone_axe", () -> new AxeItem(Tiers.STONE, new Item.Properties().attributes(AxeItem.createAttributes(Tiers.STONE, 6.0f, -3.2f))));
    public static final DeferredItem<Item> QUIET_STONE_SHOVEL = ITEMS.register("quiet_stone_shovel", () -> new ShovelItem(Tiers.STONE, new Item.Properties().attributes(ShovelItem.createAttributes(Tiers.STONE, 1.5f, -3.0f))));
    public static final DeferredItem<Item> QUIET_STONE_HOE = ITEMS.register("quiet_stone_hoe", () -> new HoeItem(Tiers.STONE, new Item.Properties().attributes(HoeItem.createAttributes(Tiers.STONE, -1, -2.0f))));
    public static final DeferredItem<Item> QUIET_STONE_SWORD = ITEMS.register("quiet_stone_sword", () -> new SwordItem(Tiers.STONE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.STONE, 3, -2.4f))));
    public static final DeferredItem<Item> AETHEL_ALLOY_PICKAXE = ITEMS.register("aethel_alloy_pickaxe", () -> new PickaxeItem(Tiers.DIAMOND, new Item.Properties().attributes(PickaxeItem.createAttributes(Tiers.DIAMOND, 1.0f, -2.8f))));
    public static final DeferredItem<Item> AETHEL_ALLOY_AXE = ITEMS.register("aethel_alloy_axe", () -> new AxeItem(Tiers.DIAMOND, new Item.Properties().attributes(AxeItem.createAttributes(Tiers.DIAMOND, 5.0f, -3.0f))));
    public static final DeferredItem<Item> AETHEL_ALLOY_SHOVEL = ITEMS.register("aethel_alloy_shovel", () -> new ShovelItem(Tiers.DIAMOND, new Item.Properties().attributes(ShovelItem.createAttributes(Tiers.DIAMOND, 1.5f, -3.0f))));
    public static final DeferredItem<Item> AETHEL_ALLOY_HOE = ITEMS.register("aethel_alloy_hoe", () -> new HoeItem(Tiers.DIAMOND, new Item.Properties().attributes(HoeItem.createAttributes(Tiers.DIAMOND, -3, 0.0f))));
    public static final DeferredItem<Item> AETHEL_ALLOY_SWORD = ITEMS.register("aethel_alloy_sword", () -> new SwordItem(Tiers.DIAMOND, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.4f))));
    public static final DeferredItem<Item> RUSTED_COPPER_HELMET = ITEMS.register("rusted_copper_helmet", () -> new ArmorItem(ArmorMaterials.IRON, ArmorItem.Type.HELMET, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(15))));
    public static final DeferredItem<Item> RUSTED_COPPER_CHESTPLATE = ITEMS.register("rusted_copper_chestplate", () -> new ArmorItem(ArmorMaterials.IRON, ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(15))));
    public static final DeferredItem<Item> RUSTED_COPPER_LEGGINGS = ITEMS.register("rusted_copper_leggings", () -> new ArmorItem(ArmorMaterials.IRON, ArmorItem.Type.LEGGINGS, new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(15))));
    public static final DeferredItem<Item> RUSTED_COPPER_BOOTS = ITEMS.register("rusted_copper_boots", () -> new ArmorItem(ArmorMaterials.IRON, ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(15))));
    public static final DeferredItem<Item> AETHEL_ALLOY_HELMET = ITEMS.register("aethel_alloy_helmet", () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(33))));
    public static final DeferredItem<Item> AETHEL_ALLOY_CHESTPLATE = ITEMS.register("aethel_alloy_chestplate", () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(33))));
    public static final DeferredItem<Item> AETHEL_ALLOY_LEGGINGS = ITEMS.register("aethel_alloy_leggings", () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(33))));
    public static final DeferredItem<Item> AETHEL_ALLOY_BOOTS = ITEMS.register("aethel_alloy_boots", () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(33))));
    public static final DeferredItem<Item> SPORE_BERRY = ITEMS.register("spore_berry", () -> new Item(new Item.Properties().food(CorridorItems.SPORE_BERRY_FOOD)));
    public static final DeferredItem<Item> REFRACTED_FRUIT = ITEMS.register("refracted_fruit", () -> new Item(new Item.Properties().food(CorridorItems.REFRACTED_FRUIT_FOOD)));
    public static final DeferredItem<Item> STILLWOOD_SAP_BOTTLE = ITEMS.register("stillwood_sap_bottle", () -> new Item(new Item.Properties().food(CorridorItems.SAP_BOTTLE_FOOD)));
    public static final DeferredItem<Item> CORRIDOR_STEW = ITEMS.register("corridor_stew", () -> new Item(new Item.Properties().food(CorridorItems.CORRIDOR_STEW_FOOD)));
    public static final DeferredItem<Item> MUSIC_DISC_QUIET_COURTYARD = ITEMS.register("music_disc_quiet_courtyard", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_quiet_courtyard")))));
    public static final DeferredItem<Item> MUSIC_DISC_RUSTED_MEGASTRUCTURE = ITEMS.register("music_disc_rusted_megastructure", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_rusted_megastructure")))));
    public static final DeferredItem<Item> MUSIC_DISC_SPOREGLOW_RIFT = ITEMS.register("music_disc_sporeglow_rift", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_sporeglow_rift")))));
    public static final DeferredItem<Item> MUSIC_DISC_FRACTURED_FIRMAMENT = ITEMS.register("music_disc_fractured_firmament", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_fractured_firmament")))));
    public static final DeferredItem<Item> MUSIC_DISC_CORRIDOR_SOVEREIGN = ITEMS.register("music_disc_corridor_sovereign", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_corridor_sovereign")))));
    public static final DeferredItem<Item> MUSIC_DISC_ARCHIVE_OF_TIME = ITEMS.register("music_disc_archive_of_time", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_archive_of_time")))));
    public static final DeferredItem<Item> MUSIC_DISC_MECHANICAL_SENTRY = ITEMS.register("music_disc_mechanical_sentry", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_mechanical_sentry")))));
    public static final DeferredItem<Item> MUSIC_DISC_SPOREGLOW_ALTAR = ITEMS.register("music_disc_sporeglow_altar", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_sporeglow_altar")))));
    public static final DeferredItem<Item> CORRIDOR_CODEX = ITEMS.register("corridor_codex", () -> new CorridorItems.CorridorCodexItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> CODEX_PAGE_1 = ITEMS.register("codex_page_1", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> CODEX_PAGE_2 = ITEMS.register("codex_page_2", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> CODEX_PAGE_3 = ITEMS.register("codex_page_3", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> CODEX_PAGE_4 = ITEMS.register("codex_page_4", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> CODEX_PAGE_5 = ITEMS.register("codex_page_5", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_ACTIVATE = SOUND_EVENTS.register("altar_activate", () -> SoundEvent.createVariableRangeEvent(id("altar_activate")));
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_RETURN = SOUND_EVENTS.register("void_return", () -> SoundEvent.createVariableRangeEvent(id("void_return")));
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_SPAWN = SOUND_EVENTS.register("boss_spawn", () -> SoundEvent.createVariableRangeEvent(id("boss_spawn")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_QUIET_COURTYARD = SOUND_EVENTS.register("music.quiet_courtyard", () -> SoundEvent.createVariableRangeEvent(id("music.quiet_courtyard")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_REFRACTED_SHALLOWS = SOUND_EVENTS.register("music.refracted_shallows", () -> SoundEvent.createVariableRangeEvent(id("music.refracted_shallows")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_RUSTED_MEGASTRUCTURE = SOUND_EVENTS.register("music.rusted_megastructure", () -> SoundEvent.createVariableRangeEvent(id("music.rusted_megastructure")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_SPOREGLOW_RIFT = SOUND_EVENTS.register("music.sporeglow_rift", () -> SoundEvent.createVariableRangeEvent(id("music.sporeglow_rift")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_FRACTURED_FIRMAMENT = SOUND_EVENTS.register("music.fractured_firmament", () -> SoundEvent.createVariableRangeEvent(id("music.fractured_firmament")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_CORRIDOR_SOVEREIGN = SOUND_EVENTS.register("music.corridor_sovereign", () -> SoundEvent.createVariableRangeEvent(id("music.corridor_sovereign")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_ARCHIVE_OF_TIME = SOUND_EVENTS.register("music.archive_of_time", () -> SoundEvent.createVariableRangeEvent(id("music.archive_of_time")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_CORRIDOR_DAWN = SOUND_EVENTS.register("music.corridor_dawn", () -> SoundEvent.createVariableRangeEvent(id("music.corridor_dawn")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_MECHANICAL_SENTRY = SOUND_EVENTS.register("music.mechanical_sentry", () -> SoundEvent.createVariableRangeEvent(id("music.mechanical_sentry")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_SPOREGLOW_ALTAR = SOUND_EVENTS.register("music.sporeglow_altar", () -> SoundEvent.createVariableRangeEvent(id("music.sporeglow_altar")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_VOID_BETWEEN = SOUND_EVENTS.register("music.void_between", () -> SoundEvent.createVariableRangeEvent(id("music.void_between")));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_FIRST_LIGHT = SOUND_EVENTS.register("music.first_light", () -> SoundEvent.createVariableRangeEvent(id("music.first_light")));

    public static final DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> MECHANICAL_SENTRY = boss("mechanical_sentry");
    public static final DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> SPOREGLOW_ALTAR = boss("sporeglow_altar");
    public static final DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> CORRIDOR_SOVEREIGN = boss("corridor_sovereign");
    public static final DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> STILLWOOD_ANCIENT = boss("stillwood_ancient");
    public static final DeferredHolder<EntityType<?>, EntityType<CorridorBoss>> REFRACT_WARDEN = boss("refract_warden");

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
        SOUND_EVENTS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MECHANICAL_SENTRY.get(), CorridorBoss.createAttributes(200, 8, 0.30).build());
            event.put(SPOREGLOW_ALTAR.get(), CorridorBoss.createAttributes(320, 11, 0.32).build());
            event.put(CORRIDOR_SOVEREIGN.get(), CorridorBoss.createAttributes(500, 15, 0.34).build());
            event.put(STILLWOOD_ANCIENT.get(), CorridorBoss.createAttributes(260, 9, 0.29).build());
            event.put(REFRACT_WARDEN.get(), CorridorBoss.createAttributes(300, 10, 0.31).build());
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                for (DeferredBlock<Block> block : new DeferredBlock[]{QUIET_STONE, STILL_WOOD_LOG, CORRIDOR_ALTAR, CORRIDOR_ANCHOR, QUIET_STONE_BRICKS, STILL_WOOD_PLANKS, RUSTED_COPPER_BLOCK, GLOW_CRYSTAL_BLOCK, AETHEL_ALLOY_BLOCK, QUIET_STONE_STAIRS, QUIET_STONE_SLAB, QUIET_STONE_WALL, QUIET_STONE_BRICK_STAIRS, QUIET_STONE_BRICK_SLAB, QUIET_STONE_BRICK_WALL, QUIET_STONE_BUTTON, QUIET_STONE_PRESSURE_PLATE, STRIPPED_STILL_WOOD_LOG, STILL_WOOD_STAIRS, STILL_WOOD_SLAB, STILL_WOOD_FENCE, STILL_WOOD_FENCE_GATE, STILL_WOOD_DOOR, STILL_WOOD_TRAPDOOR, STILL_WOOD_BUTTON, STILL_WOOD_PRESSURE_PLATE, POLISHED_QUIET_STONE, POLISHED_QUIET_STONE_STAIRS, POLISHED_QUIET_STONE_SLAB, POLISHED_QUIET_STONE_WALL, QUIET_STONE_TILES, QUIET_STONE_TILE_STAIRS, QUIET_STONE_TILE_SLAB, QUIET_STONE_TILE_WALL, CHISELED_QUIET_STONE, STILL_WOOD_WOOD, STRIPPED_STILL_WOOD_WOOD, GLOW_CRYSTAL_ORE, RUSTED_COPPER_ORE, SPORE_LANTERN, REFRACTED_GLASS, CHRONO_BLOCK}) {
                    event.accept(block.get());
                }
            } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(QUIET_STONE_PICKAXE.get());
                event.accept(RUIN_COMPASS.get());
                event.accept(SPORE_WARD.get());
                event.accept(REFRACTED_GLIDER.get());
                event.accept(RUSTED_LIFT_HOOK.get());
                event.accept(QUIET_STONE_SHARD.get());
                event.accept(GLOW_CRYSTAL.get());
                event.accept(RUSTED_COPPER_INGOT.get());
                event.accept(RUSTED_COPPER_NUGGET.get());
                event.accept(AETHEL_ALLOY_NUGGET.get());
                event.accept(SPORE_CLUSTER.get());
                event.accept(REFRACTED_SHARD.get());
                event.accept(CHRONO_SHARD.get());
                event.accept(STILLWOOD_SAP.get());
                event.accept(QUIET_STONE_AXE.get());
                event.accept(QUIET_STONE_SHOVEL.get());
                event.accept(QUIET_STONE_HOE.get());
                event.accept(QUIET_STONE_SWORD.get());
                event.accept(AETHEL_ALLOY_PICKAXE.get());
                event.accept(AETHEL_ALLOY_AXE.get());
                event.accept(AETHEL_ALLOY_SHOVEL.get());
                event.accept(AETHEL_ALLOY_HOE.get());
                event.accept(AETHEL_ALLOY_SWORD.get());
                event.accept(RUSTED_COPPER_HELMET.get());
                event.accept(RUSTED_COPPER_CHESTPLATE.get());
                event.accept(RUSTED_COPPER_LEGGINGS.get());
                event.accept(RUSTED_COPPER_BOOTS.get());
                event.accept(AETHEL_ALLOY_HELMET.get());
                event.accept(AETHEL_ALLOY_CHESTPLATE.get());
                event.accept(AETHEL_ALLOY_LEGGINGS.get());
                event.accept(AETHEL_ALLOY_BOOTS.get());
                event.accept(SPORE_BERRY.get());
                event.accept(REFRACTED_FRUIT.get());
                event.accept(STILLWOOD_SAP_BOTTLE.get());
                event.accept(CORRIDOR_STEW.get());
                event.accept(MUSIC_DISC_QUIET_COURTYARD.get());
                event.accept(MUSIC_DISC_RUSTED_MEGASTRUCTURE.get());
                event.accept(MUSIC_DISC_SPOREGLOW_RIFT.get());
                event.accept(MUSIC_DISC_FRACTURED_FIRMAMENT.get());
                event.accept(MUSIC_DISC_CORRIDOR_SOVEREIGN.get());
                event.accept(MUSIC_DISC_ARCHIVE_OF_TIME.get());
                event.accept(MUSIC_DISC_MECHANICAL_SENTRY.get());
                event.accept(MUSIC_DISC_SPOREGLOW_ALTAR.get());
                event.accept(CORRIDOR_CODEX.get());
                event.accept(CODEX_PAGE_1.get());
                event.accept(CODEX_PAGE_2.get());
                event.accept(CODEX_PAGE_3.get());
                event.accept(CODEX_PAGE_4.get());
                event.accept(CODEX_PAGE_5.get());
            }
        });
        // 死亡不掉关键道具：死亡瞬间收进服务端暂存，重生后 tick 归还。
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) CorridorItems.stashKeyItems(player);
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
            CorridorItems.restoreKeyItems(player);
            if (!player.level().dimension().equals(DIMENSION)) continue;
            if (!player.onGround() && player.getDeltaMovement().y < -0.5) {
                player.setDeltaMovement(player.getDeltaMovement()
                        .multiply(1.0, AethelZeroConfig.slowFallFactor, 1.0));
                player.hurtMarked = true;
                player.fallDistance *= AethelZeroConfig.fallDistanceFactor;
            }
            CorridorItems.tickWard(player, player.getInventory().contains(new ItemStack(SPORE_WARD.get())));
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
                level.playSound(null, dest, VOID_RETURN.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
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
            level.playSound(null, pos, ALTAR_ACTIVATE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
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

    /** 回廊锚点：空手右键登记进自己的锚点网，再右键传到下一个锚点，潜行右键注销。 */
    static class AnchorBlock extends Block {
        AnchorBlock() {
            super(BlockBehaviour.Properties.of().strength(3.0f, 9.0f)
                    .requiresCorrectToolForDrops().lightLevel(state -> 10));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)
                    || !(level instanceof ServerLevel serverLevel)) {
                return InteractionResult.SUCCESS;
            }
            CorridorItems.useAnchor(serverPlayer, serverLevel, pos);
            return InteractionResult.CONSUME;
        }
    }
}
