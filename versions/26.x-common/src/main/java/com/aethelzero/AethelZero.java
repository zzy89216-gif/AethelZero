// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero;

// 主入口：注册方块/物品/实体、祭坛传送、虚空折返与微重力。服务端逻辑在此，客户端渲染见 client 包。

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.aethelzero.config.AethelZeroConfig;
import com.aethelzero.compat.Compat;
import com.aethelzero.data.AnchorState;
import com.aethelzero.entity.CorridorBoss;
import com.aethelzero.item.CorridorItems;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import java.util.Set;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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

    public static final Block QUIET_STONE = registerBlock("quiet_stone", props -> new Block(props), BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops());
    public static final Block STILL_WOOD_LOG = registerBlock("still_wood_log", props -> new Block(props), BlockBehaviour.Properties.of().strength(2.0f));
    public static final Block CORRIDOR_ALTAR = registerBlock("corridor_altar", props -> new AltarBlock(props), BlockBehaviour.Properties.of().strength(3.0f, 9.0f).requiresCorrectToolForDrops());
    public static final Block CORRIDOR_ANCHOR = registerBlock("corridor_anchor", props -> new AnchorBlock(props), BlockBehaviour.Properties.of().strength(3.0f, 9.0f).requiresCorrectToolForDrops().lightLevel(state -> 10));
    public static final Block QUIET_STONE_BRICKS = registerBlock("quiet_stone_bricks", props -> new Block(props), BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops());
    public static final Block STILL_WOOD_PLANKS = registerBlock("still_wood_planks", props -> new Block(props), BlockBehaviour.Properties.of().strength(2.0f));
    public static final Block RUSTED_COPPER_BLOCK = registerBlock("rusted_copper_block", props -> new Block(props), BlockBehaviour.Properties.of().strength(3.0f, 6.0f).requiresCorrectToolForDrops());
    public static final Block GLOW_CRYSTAL_BLOCK = registerBlock("glow_crystal_block", props -> new Block(props), BlockBehaviour.Properties.of().strength(1.5f).lightLevel(state -> 12));
    public static final Block AETHEL_ALLOY_BLOCK = registerBlock("aethel_alloy_block", props -> new Block(props), BlockBehaviour.Properties.of().strength(5.0f, 12.0f).requiresCorrectToolForDrops());
    // 建材变种（原版互通）：静石/静石砖/苍木的楼梯、台阶、墙、栅栏、门等。
    public static final Block QUIET_STONE_STAIRS = registerBlock("quiet_stone_stairs", props -> new StairBlock(QUIET_STONE.defaultBlockState(), props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE));
    public static final Block QUIET_STONE_SLAB = registerBlock("quiet_stone_slab", props -> new SlabBlock(props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE));
    public static final Block QUIET_STONE_WALL = registerBlock("quiet_stone_wall", props -> new WallBlock(props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE));
    public static final Block QUIET_STONE_BRICK_STAIRS = registerBlock("quiet_stone_brick_stairs", props -> new StairBlock(QUIET_STONE_BRICKS.defaultBlockState(), props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS));
    public static final Block QUIET_STONE_BRICK_SLAB = registerBlock("quiet_stone_brick_slab", props -> new SlabBlock(props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS));
    public static final Block QUIET_STONE_BRICK_WALL = registerBlock("quiet_stone_brick_wall", props -> new WallBlock(props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_BRICKS));
    public static final Block QUIET_STONE_BUTTON = registerBlock("quiet_stone_button", props -> new ButtonBlock(BlockSetType.STONE, 20, props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE).noCollision());
    public static final Block QUIET_STONE_PRESSURE_PLATE = registerBlock("quiet_stone_pressure_plate", props -> new PressurePlateBlock(BlockSetType.STONE, props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE).noCollision());
    public static final Block STRIPPED_STILL_WOOD_LOG = registerBlock("stripped_still_wood_log", props -> new Block(props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_LOG));
    public static final Block STILL_WOOD_STAIRS = registerBlock("still_wood_stairs", props -> new StairBlock(STILL_WOOD_PLANKS.defaultBlockState(), props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS));
    public static final Block STILL_WOOD_SLAB = registerBlock("still_wood_slab", props -> new SlabBlock(props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS));
    public static final Block STILL_WOOD_FENCE = registerBlock("still_wood_fence", props -> new FenceBlock(props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS));
    public static final Block STILL_WOOD_FENCE_GATE = registerBlock("still_wood_fence_gate", props -> new FenceGateBlock(WoodType.OAK, props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS));
    public static final Block STILL_WOOD_DOOR = registerBlock("still_wood_door", props -> new DoorBlock(BlockSetType.OAK, props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS).noOcclusion());
    public static final Block STILL_WOOD_TRAPDOOR = registerBlock("still_wood_trapdoor", props -> new TrapDoorBlock(BlockSetType.OAK, props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS).noOcclusion());
    public static final Block STILL_WOOD_BUTTON = registerBlock("still_wood_button", props -> new ButtonBlock(BlockSetType.OAK, 30, props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS).noCollision());
    public static final Block STILL_WOOD_PRESSURE_PLATE = registerBlock("still_wood_pressure_plate", props -> new PressurePlateBlock(BlockSetType.OAK, props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_PLANKS).noCollision());
    public static final Item RUIN_COMPASS = registerItem("ruin_compass", props -> new CorridorItems.RuinCompassItem(props), new Item.Properties().stacksTo(1));
    public static final Item RUSTED_KEY = registerItem("rusted_key", props -> new Item(props), new Item.Properties().stacksTo(1));
    public static final Item RESONANCE_CORE = registerItem("resonance_core", props -> new Item(props), new Item.Properties().stacksTo(1));
    public static final Item AETHEL_ALLOY_INGOT = registerItem("aethel_alloy_ingot", props -> new Item(props), new Item.Properties());
    public static final Item CHRONO_CORE = registerItem("chrono_core", props -> new Item(props), new Item.Properties().stacksTo(1));
    public static final Item CORRIDOR_RELIC = registerItem("corridor_relic", props -> new CorridorItems.CorridorRelicItem(props), new Item.Properties().stacksTo(1));
    public static final Item SPORE_WARD = registerItem("spore_ward", props -> new Item(props), new Item.Properties().stacksTo(1));
    public static final Item REFRACTED_GLIDER = registerItem("refracted_glider", props -> new CorridorItems.RefractedGliderItem(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item RUSTED_LIFT_HOOK = registerItem("rusted_lift_hook", props -> new CorridorItems.RustedLiftHookItem(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item QUIET_STONE_PICKAXE = registerItem("quiet_stone_pickaxe", props -> new Item(props), new Item.Properties().pickaxe(ToolMaterial.STONE, 1.0f, -2.8f));

    // 0.4.0 内容扩充：建材变种、矿石、灯笼、折光玻璃、时序块。
    public static final Block POLISHED_QUIET_STONE = registerBlock("polished_quiet_stone", props -> new Block(props), BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops());
    public static final Block POLISHED_QUIET_STONE_STAIRS = registerBlock("polished_quiet_stone_stairs", props -> new StairBlock(POLISHED_QUIET_STONE.defaultBlockState(), props), BlockBehaviour.Properties.ofFullCopy(POLISHED_QUIET_STONE));
    public static final Block POLISHED_QUIET_STONE_SLAB = registerBlock("polished_quiet_stone_slab", props -> new SlabBlock(props), BlockBehaviour.Properties.ofFullCopy(POLISHED_QUIET_STONE));
    public static final Block POLISHED_QUIET_STONE_WALL = registerBlock("polished_quiet_stone_wall", props -> new WallBlock(props), BlockBehaviour.Properties.ofFullCopy(POLISHED_QUIET_STONE));
    public static final Block QUIET_STONE_TILES = registerBlock("quiet_stone_tiles", props -> new Block(props), BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops());
    public static final Block QUIET_STONE_TILE_STAIRS = registerBlock("quiet_stone_tile_stairs", props -> new StairBlock(QUIET_STONE_TILES.defaultBlockState(), props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_TILES));
    public static final Block QUIET_STONE_TILE_SLAB = registerBlock("quiet_stone_tile_slab", props -> new SlabBlock(props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_TILES));
    public static final Block QUIET_STONE_TILE_WALL = registerBlock("quiet_stone_tile_wall", props -> new WallBlock(props), BlockBehaviour.Properties.ofFullCopy(QUIET_STONE_TILES));
    public static final Block CHISELED_QUIET_STONE = registerBlock("chiseled_quiet_stone", props -> new Block(props), BlockBehaviour.Properties.of().strength(1.5f, 6.0f).requiresCorrectToolForDrops());
    public static final Block STILL_WOOD_WOOD = registerBlock("still_wood_wood", props -> new Block(props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_LOG));
    public static final Block STRIPPED_STILL_WOOD_WOOD = registerBlock("stripped_still_wood_wood", props -> new Block(props), BlockBehaviour.Properties.ofFullCopy(STILL_WOOD_LOG));
    public static final Block GLOW_CRYSTAL_ORE = registerBlock("glow_crystal_ore", props -> new Block(props), BlockBehaviour.Properties.of().strength(3.0f, 3.0f).requiresCorrectToolForDrops());
    public static final Block RUSTED_COPPER_ORE = registerBlock("rusted_copper_ore", props -> new Block(props), BlockBehaviour.Properties.of().strength(3.0f, 3.0f).requiresCorrectToolForDrops());
    public static final Block SPORE_LANTERN = registerBlock("spore_lantern", props -> new Block(props), BlockBehaviour.Properties.of().strength(0.6f).lightLevel(state -> 14).noOcclusion());
    public static final Block REFRACTED_GLASS = registerBlock("refracted_glass", props -> new Block(props), BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS));
    public static final Block CHRONO_BLOCK = registerBlock("chrono_block", props -> new Block(props), BlockBehaviour.Properties.of().strength(5.0f, 12.0f).requiresCorrectToolForDrops().lightLevel(state -> 7));
    // 0.4.0 材料、工具武器、盔甲、食物、唱片与典籍残页。
    public static final Item QUIET_STONE_SHARD = registerItem("quiet_stone_shard", props -> new Item(props), new Item.Properties());
    public static final Item GLOW_CRYSTAL = registerItem("glow_crystal", props -> new Item(props), new Item.Properties());
    public static final Item RUSTED_COPPER_INGOT = registerItem("rusted_copper_ingot", props -> new Item(props), new Item.Properties());
    public static final Item RUSTED_COPPER_NUGGET = registerItem("rusted_copper_nugget", props -> new Item(props), new Item.Properties());
    public static final Item AETHEL_ALLOY_NUGGET = registerItem("aethel_alloy_nugget", props -> new Item(props), new Item.Properties());
    public static final Item SPORE_CLUSTER = registerItem("spore_cluster", props -> new Item(props), new Item.Properties());
    public static final Item REFRACTED_SHARD = registerItem("refracted_shard", props -> new Item(props), new Item.Properties());
    public static final Item CHRONO_SHARD = registerItem("chrono_shard", props -> new Item(props), new Item.Properties());
    public static final Item STILLWOOD_SAP = registerItem("stillwood_sap", props -> new Item(props), new Item.Properties());
    public static final Item QUIET_STONE_AXE = registerItem("quiet_stone_axe", props -> new Item(props), new Item.Properties().axe(ToolMaterial.STONE, 6.0f, -3.2f));
    public static final Item QUIET_STONE_SHOVEL = registerItem("quiet_stone_shovel", props -> new Item(props), new Item.Properties().shovel(ToolMaterial.STONE, 1.5f, -3.0f));
    public static final Item QUIET_STONE_HOE = registerItem("quiet_stone_hoe", props -> new Item(props), new Item.Properties().hoe(ToolMaterial.STONE, -1f, -2.0f));
    public static final Item QUIET_STONE_SWORD = registerItem("quiet_stone_sword", props -> new Item(props), new Item.Properties().sword(ToolMaterial.STONE, 3.0f, -2.4f));
    public static final Item AETHEL_ALLOY_PICKAXE = registerItem("aethel_alloy_pickaxe", props -> new Item(props), new Item.Properties().pickaxe(ToolMaterial.DIAMOND, 1.0f, -2.8f));
    public static final Item AETHEL_ALLOY_AXE = registerItem("aethel_alloy_axe", props -> new Item(props), new Item.Properties().axe(ToolMaterial.DIAMOND, 5.0f, -3.0f));
    public static final Item AETHEL_ALLOY_SHOVEL = registerItem("aethel_alloy_shovel", props -> new Item(props), new Item.Properties().shovel(ToolMaterial.DIAMOND, 1.5f, -3.0f));
    public static final Item AETHEL_ALLOY_HOE = registerItem("aethel_alloy_hoe", props -> new Item(props), new Item.Properties().hoe(ToolMaterial.DIAMOND, -3f, 0.0f));
    public static final Item AETHEL_ALLOY_SWORD = registerItem("aethel_alloy_sword", props -> new Item(props), new Item.Properties().sword(ToolMaterial.DIAMOND, 3.0f, -2.4f));
    public static final Item RUSTED_COPPER_HELMET = registerItem("rusted_copper_helmet", props -> new Item(props), new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.HELMET));
    public static final Item RUSTED_COPPER_CHESTPLATE = registerItem("rusted_copper_chestplate", props -> new Item(props), new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.CHESTPLATE));
    public static final Item RUSTED_COPPER_LEGGINGS = registerItem("rusted_copper_leggings", props -> new Item(props), new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.LEGGINGS));
    public static final Item RUSTED_COPPER_BOOTS = registerItem("rusted_copper_boots", props -> new Item(props), new Item.Properties().humanoidArmor(ArmorMaterials.IRON, ArmorType.BOOTS));
    public static final Item AETHEL_ALLOY_HELMET = registerItem("aethel_alloy_helmet", props -> new Item(props), new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.HELMET));
    public static final Item AETHEL_ALLOY_CHESTPLATE = registerItem("aethel_alloy_chestplate", props -> new Item(props), new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.CHESTPLATE));
    public static final Item AETHEL_ALLOY_LEGGINGS = registerItem("aethel_alloy_leggings", props -> new Item(props), new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.LEGGINGS));
    public static final Item AETHEL_ALLOY_BOOTS = registerItem("aethel_alloy_boots", props -> new Item(props), new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.BOOTS));
    public static final Item SPORE_BERRY = registerItem("spore_berry", props -> new Item(props), new Item.Properties().food(CorridorItems.SPORE_BERRY_FOOD, CorridorItems.SPORE_BERRY_CONSUMABLE));
    public static final Item REFRACTED_FRUIT = registerItem("refracted_fruit", props -> new Item(props), new Item.Properties().food(CorridorItems.REFRACTED_FRUIT_FOOD, CorridorItems.REFRACTED_FRUIT_CONSUMABLE));
    public static final Item STILLWOOD_SAP_BOTTLE = registerItem("stillwood_sap_bottle", props -> new Item(props), new Item.Properties().food(CorridorItems.SAP_BOTTLE_FOOD, CorridorItems.SAP_BOTTLE_CONSUMABLE));
    public static final Item CORRIDOR_STEW = registerItem("corridor_stew", props -> new Item(props), new Item.Properties().food(CorridorItems.CORRIDOR_STEW_FOOD, CorridorItems.CORRIDOR_STEW_CONSUMABLE));
    public static final Item MUSIC_DISC_QUIET_COURTYARD = registerItem("music_disc_quiet_courtyard", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_quiet_courtyard"))));
    public static final Item MUSIC_DISC_RUSTED_MEGASTRUCTURE = registerItem("music_disc_rusted_megastructure", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_rusted_megastructure"))));
    public static final Item MUSIC_DISC_SPOREGLOW_RIFT = registerItem("music_disc_sporeglow_rift", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_sporeglow_rift"))));
    public static final Item MUSIC_DISC_FRACTURED_FIRMAMENT = registerItem("music_disc_fractured_firmament", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_fractured_firmament"))));
    public static final Item MUSIC_DISC_CORRIDOR_SOVEREIGN = registerItem("music_disc_corridor_sovereign", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_corridor_sovereign"))));
    public static final Item MUSIC_DISC_ARCHIVE_OF_TIME = registerItem("music_disc_archive_of_time", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_archive_of_time"))));
    public static final Item MUSIC_DISC_MECHANICAL_SENTRY = registerItem("music_disc_mechanical_sentry", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_mechanical_sentry"))));
    public static final Item MUSIC_DISC_SPOREGLOW_ALTAR = registerItem("music_disc_sporeglow_altar", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, id("music_disc_sporeglow_altar"))));
    public static final Item CORRIDOR_CODEX = registerItem("corridor_codex", props -> new CorridorItems.CorridorCodexItem(props), new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final Item CODEX_PAGE_1 = registerItem("codex_page_1", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item CODEX_PAGE_2 = registerItem("codex_page_2", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item CODEX_PAGE_3 = registerItem("codex_page_3", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item CODEX_PAGE_4 = registerItem("codex_page_4", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item CODEX_PAGE_5 = registerItem("codex_page_5", props -> new Item(props), new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    // 原创配乐与音效事件（群系音乐、唱片、祭坛/折返）。
    public static final SoundEvent ALTAR_ACTIVATE = registerSound("altar_activate");
    public static final SoundEvent VOID_RETURN = registerSound("void_return");
    public static final SoundEvent BOSS_SPAWN = registerSound("boss_spawn");
    public static final SoundEvent MUSIC_QUIET_COURTYARD = registerSound("music.quiet_courtyard");
    public static final SoundEvent MUSIC_REFRACTED_SHALLOWS = registerSound("music.refracted_shallows");
    public static final SoundEvent MUSIC_RUSTED_MEGASTRUCTURE = registerSound("music.rusted_megastructure");
    public static final SoundEvent MUSIC_SPOREGLOW_RIFT = registerSound("music.sporeglow_rift");
    public static final SoundEvent MUSIC_FRACTURED_FIRMAMENT = registerSound("music.fractured_firmament");
    public static final SoundEvent MUSIC_CORRIDOR_SOVEREIGN = registerSound("music.corridor_sovereign");
    public static final SoundEvent MUSIC_ARCHIVE_OF_TIME = registerSound("music.archive_of_time");
    public static final SoundEvent MUSIC_CORRIDOR_DAWN = registerSound("music.corridor_dawn");
    public static final SoundEvent MUSIC_MECHANICAL_SENTRY = registerSound("music.mechanical_sentry");
    public static final SoundEvent MUSIC_SPOREGLOW_ALTAR = registerSound("music.sporeglow_altar");
    public static final SoundEvent MUSIC_VOID_BETWEEN = registerSound("music.void_between");
    public static final SoundEvent MUSIC_FIRST_LIGHT = registerSound("music.first_light");

    public static final EntityType<CorridorBoss> MECHANICAL_SENTRY = registerBoss("mechanical_sentry", 200, 8, 0.30);
    public static final EntityType<CorridorBoss> SPOREGLOW_ALTAR = registerBoss("sporeglow_altar", 320, 11, 0.32);
    public static final EntityType<CorridorBoss> CORRIDOR_SOVEREIGN = registerBoss("corridor_sovereign", 500, 15, 0.34);
    public static final EntityType<CorridorBoss> STILLWOOD_ANCIENT = registerBoss("stillwood_ancient", 260, 9, 0.29);
    public static final EntityType<CorridorBoss> REFRACT_WARDEN = registerBoss("refract_warden", 300, 10, 0.31);

    private static EntityType<CorridorBoss> registerBoss(String name, double health, double damage, double speed) {
        EntityType<CorridorBoss> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id(name),
                EntityType.Builder.of(CorridorBoss::new, MobCategory.MONSTER)
                        .sized(1.2f, 2.6f).clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, id(name))));
        FabricDefaultAttributeRegistry.register(type, CorridorBoss.createAttributes(health, damage, speed));
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, id(name + "_spawn_egg"));
        Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().setId(eggKey).spawnEgg(type)));
        return type;
    }

    /** 安全平台地板高度（寂静石庭高度带，可配置），落点在其上方一格。 */
    static int platformY() {
        return AethelZeroConfig.platformY;
    }

    static BlockPos landing() {
        return new BlockPos(0, platformY() + 1, 2);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static Block registerBlock(String name,
                                       java.util.function.Function<BlockBehaviour.Properties, Block> factory,
                                       BlockBehaviour.Properties properties) {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(name));
        Block block = factory.apply(properties.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    private static Item registerItem(String name,
                                     java.util.function.Function<Item.Properties, Item> factory,
                                     Item.Properties properties) {
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, itemKey,
                factory.apply(properties.setId(itemKey)));
    }

    private static SoundEvent registerSound(String name) {
        Identifier soundId = id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, soundId,
                SoundEvent.createVariableRangeEvent(soundId));
    }

    @Override
    public void onInitialize() {
        AethelZeroConfig.load(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
        Compat.logDetected();
        // 死亡不掉关键道具：死亡瞬间收进服务端暂存，重生后 tick 归还。
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player) CorridorItems.stashKeyItems(player);
            return true;
        });
        // 苍木燃料走原版 logs_that_burn / wooden_* 标签（见 data/minecraft/tags），26.1 与 26.3 通用。
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> {
            entries.accept(QUIET_STONE);
            entries.accept(STILL_WOOD_LOG);
            entries.accept(CORRIDOR_ALTAR);
            entries.accept(CORRIDOR_ANCHOR);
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
            entries.accept(POLISHED_QUIET_STONE); entries.accept(POLISHED_QUIET_STONE_STAIRS); entries.accept(POLISHED_QUIET_STONE_SLAB); entries.accept(POLISHED_QUIET_STONE_WALL); entries.accept(QUIET_STONE_TILES); entries.accept(QUIET_STONE_TILE_STAIRS); entries.accept(QUIET_STONE_TILE_SLAB); entries.accept(QUIET_STONE_TILE_WALL); entries.accept(CHISELED_QUIET_STONE); entries.accept(STILL_WOOD_WOOD); entries.accept(STRIPPED_STILL_WOOD_WOOD); entries.accept(GLOW_CRYSTAL_ORE); entries.accept(RUSTED_COPPER_ORE); entries.accept(SPORE_LANTERN); entries.accept(REFRACTED_GLASS); entries.accept(CHRONO_BLOCK);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> { entries.accept(QUIET_STONE_PICKAXE); entries.accept(RUIN_COMPASS); entries.accept(SPORE_WARD); entries.accept(REFRACTED_GLIDER); entries.accept(RUSTED_LIFT_HOOK); entries.accept(QUIET_STONE_SHARD); entries.accept(GLOW_CRYSTAL); entries.accept(RUSTED_COPPER_INGOT); entries.accept(RUSTED_COPPER_NUGGET); entries.accept(AETHEL_ALLOY_NUGGET); entries.accept(SPORE_CLUSTER); entries.accept(REFRACTED_SHARD); entries.accept(CHRONO_SHARD); entries.accept(STILLWOOD_SAP); entries.accept(QUIET_STONE_AXE); entries.accept(QUIET_STONE_SHOVEL); entries.accept(QUIET_STONE_HOE); entries.accept(QUIET_STONE_SWORD); entries.accept(AETHEL_ALLOY_PICKAXE); entries.accept(AETHEL_ALLOY_AXE); entries.accept(AETHEL_ALLOY_SHOVEL); entries.accept(AETHEL_ALLOY_HOE); entries.accept(AETHEL_ALLOY_SWORD); entries.accept(RUSTED_COPPER_HELMET); entries.accept(RUSTED_COPPER_CHESTPLATE); entries.accept(RUSTED_COPPER_LEGGINGS); entries.accept(RUSTED_COPPER_BOOTS); entries.accept(AETHEL_ALLOY_HELMET); entries.accept(AETHEL_ALLOY_CHESTPLATE); entries.accept(AETHEL_ALLOY_LEGGINGS); entries.accept(AETHEL_ALLOY_BOOTS); entries.accept(SPORE_BERRY); entries.accept(REFRACTED_FRUIT); entries.accept(STILLWOOD_SAP_BOTTLE); entries.accept(CORRIDOR_STEW); entries.accept(MUSIC_DISC_QUIET_COURTYARD); entries.accept(MUSIC_DISC_RUSTED_MEGASTRUCTURE); entries.accept(MUSIC_DISC_SPOREGLOW_RIFT); entries.accept(MUSIC_DISC_FRACTURED_FIRMAMENT); entries.accept(MUSIC_DISC_CORRIDOR_SOVEREIGN); entries.accept(MUSIC_DISC_ARCHIVE_OF_TIME); entries.accept(MUSIC_DISC_MECHANICAL_SENTRY); entries.accept(MUSIC_DISC_SPOREGLOW_ALTAR); entries.accept(CORRIDOR_CODEX); entries.accept(CODEX_PAGE_1); entries.accept(CODEX_PAGE_2); entries.accept(CODEX_PAGE_3); entries.accept(CODEX_PAGE_4); entries.accept(CODEX_PAGE_5); });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                CorridorItems.restoreKeyItems(player);
                if (!player.level().dimension().equals(DIMENSION)) continue;
                // 维度规则：微重力缓降（摔落伤害减半靠 fallDistance 折算），孢光护符免减益占位
                if (!player.onGround() && player.getDeltaMovement().y < -0.5) {
                    player.setDeltaMovement(player.getDeltaMovement().multiply(1.0, AethelZeroConfig.slowFallFactor, 1.0));
                    // 服务端改速度必须标记同步，否则客户端预测会回弹（联机尤其明显）。
                    if (player instanceof ServerPlayer serverPlayer) serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(serverPlayer));
                    player.fallDistance *= AethelZeroConfig.fallDistanceFactor;
                }
                CorridorItems.tickWard(player, player.getInventory().contains(new ItemStack(SPORE_WARD)));
                AnchorState anchorState = AnchorState.get(server);
                if (player.onGround() && player.getY() >= 0) {
                    anchorState.setAnchor(player.getUUID(), player.blockPosition());
                }
                if (player.getY() < AethelZeroConfig.voidReturnY) {
                    ServerLevel level = server.getLevel(DIMENSION);
                    if (level == null) continue;
                    BlockPos anchor = anchorState.anchor(player.getUUID());
                    // 锚点已被挖掉/堵住就回安全平台，不把人送进虚空或方块里。
                    // 锚点区块没加载就不强行读方块（会同步加载/生成区块卡主线程），回安全平台。
                    boolean useAnchor = anchor != null
                            && level.hasChunk(anchor.getX() >> 4, anchor.getZ() >> 4)
                            && isSafeStand(level, anchor);
                    BlockPos dest = useAnchor ? anchor : landing();
                    if (!useAnchor) ensurePlatform(level, anchorState);
                    level.playSound(null, dest, VOID_RETURN, SoundSource.PLAYERS, 1.0f, 1.0f);
                    player.teleportTo(level, dest.getX() + 0.5, dest.getY(),
                            dest.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), false);
                    player.setDeltaMovement(0, 0, 0);
                    player.fallDistance = 0;
                }
            }
        });
        LOGGER.info("AethelZero loaded");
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
        AltarBlock(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            boolean inDimension = level.dimension().equals(DIMENSION);
            level.playSound(null, pos, ALTAR_ACTIVATE, SoundSource.BLOCKS, 1.0f, 1.0f);
            ServerLevel target = serverPlayer.level().getServer().getLevel(inDimension ? Level.OVERWORLD : DIMENSION);
            if (target == null) return InteractionResult.FAIL;
            if (inDimension) {
                BlockPos spawn = target.getRespawnData().pos();
                serverPlayer.teleportTo(target, spawn.getX() + 0.5, spawn.getY() + 1.0,
                        spawn.getZ() + 0.5, Set.of(), serverPlayer.getYRot(), serverPlayer.getXRot(), false);
            } else {
                // 进维度前强制保证安全平台存在，落点不窒息、不坠落；首次进入记锚点。
                AnchorState anchorState = AnchorState.get(serverPlayer.level().getServer());
                ensurePlatform(target, anchorState);
                if (anchorState.markEntered(serverPlayer.getUUID())) {
                    anchorState.setAnchor(serverPlayer.getUUID(), landing());
                }
                serverPlayer.teleportTo(target, landing().getX() + 0.5, landing().getY(),
                        landing().getZ() + 0.5, Set.of(), serverPlayer.getYRot(), serverPlayer.getXRot(), false);
                serverPlayer.setDeltaMovement(0, 0, 0);
                serverPlayer.fallDistance = 0;
            }
            return InteractionResult.CONSUME;
        }
    }

    /** 回廊锚点：空手右键登记进自己的锚点网，再右键传到下一个锚点，潜行右键注销。 */
    static class AnchorBlock extends Block {
        AnchorBlock(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)
                    || !(level instanceof ServerLevel serverLevel)) {
                return InteractionResult.SUCCESS;
            }
            CorridorItems.useAnchor(serverPlayer, serverLevel, pos);
            return InteractionResult.CONSUME;
        }
    }
}
