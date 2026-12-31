// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.neoforge;

import com.aethelzero.AethelZero;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import net.minecraft.resources.ResourceLocation;

/** JEI 可选插件（NeoForge）：配方自动显示，只声明入口，compileOnly 不硬依赖。 */
@JeiPlugin
public class AethelZeroJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return AethelZero.id("jei_plugin");
    }

}
