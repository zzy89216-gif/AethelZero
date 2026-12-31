// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

/** Mod Menu 可选入口：装了 Cloth Config 才给配置界面，否则无界面（改配置文件）。 */
public class AethelZeroModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (!FabricLoader.getInstance().isModLoaded("cloth-config")) {
            return parent -> null;
        }
        return ClothConfigScreen::create;
    }
}
