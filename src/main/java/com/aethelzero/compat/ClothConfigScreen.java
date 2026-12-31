// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.compat;

import com.aethelzero.config.AethelZeroConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Cloth Config 配置界面，只在 Cloth Config 在场时加载（见 AethelZeroModMenu）。 */
final class ClothConfigScreen {
    private ClothConfigScreen() {
    }

    static Screen create(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("config.aethelzero.title"));
        ConfigCategory general = builder.getOrCreateCategory(
                Component.translatable("config.aethelzero.category.general"));
        ConfigEntryBuilder entries = builder.entryBuilder();
        general.addEntry(entries.startIntField(
                        Component.translatable("config.aethelzero.platform_y"), AethelZeroConfig.platformY)
                .setDefaultValue(160).setMin(16).setMax(300)
                .setSaveConsumer(value -> AethelZeroConfig.platformY = value).build());
        general.addEntry(entries.startIntField(
                        Component.translatable("config.aethelzero.void_return_y"), AethelZeroConfig.voidReturnY)
                .setDefaultValue(-16).setMin(-64).setMax(64)
                .setSaveConsumer(value -> AethelZeroConfig.voidReturnY = value).build());
        general.addEntry(entries.startDoubleField(
                        Component.translatable("config.aethelzero.slow_fall_factor"), AethelZeroConfig.slowFallFactor)
                .setDefaultValue(0.92).setMin(0.5).setMax(1.0)
                .setSaveConsumer(value -> AethelZeroConfig.slowFallFactor = value).build());
        general.addEntry(entries.startBooleanToggle(
                        Component.translatable("config.aethelzero.test_ruin"), AethelZeroConfig.testRuin)
                .setDefaultValue(true)
                .setSaveConsumer(value -> AethelZeroConfig.testRuin = value).build());
        builder.setSavingRunnable(AethelZeroConfig::save);
        return builder.build();
    }
}
