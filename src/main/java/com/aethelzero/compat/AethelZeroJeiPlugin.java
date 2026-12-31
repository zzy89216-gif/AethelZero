// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.compat;

import com.aethelzero.AethelZero;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import net.minecraft.resources.ResourceLocation;

/**
 * JEI 可选插件：标准配方 JEI 自动显示，本插件只声明入口。
 * compileOnly + jei_mod_plugin 入口点，没装 JEI 时本类永不加载。
 */
@JeiPlugin
public class AethelZeroJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return AethelZero.id("jei_plugin");
    }

}
