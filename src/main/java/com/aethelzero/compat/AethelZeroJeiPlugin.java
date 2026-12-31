// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.compat;

import com.aethelzero.AethelZero;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * JEI 可选插件：标准配方 JEI 自动显示，这里只给祭坛/推进道具加信息页。
 * compileOnly + jei_mod_plugin 入口点，没装 JEI 时本类永不加载。
 */
@JeiPlugin
public class AethelZeroJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return AethelZero.id("jei_plugin");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(VanillaTypes.ITEM_STACK, new ItemStack(AethelZero.CORRIDOR_ALTAR),
                Component.translatable("jei.aethelzero.info.corridor_altar"));
        registration.addIngredientInfo(VanillaTypes.ITEM_STACK, new ItemStack(AethelZero.RUIN_COMPASS),
                Component.translatable("jei.aethelzero.info.ruin_compass"));
        registration.addIngredientInfo(VanillaTypes.ITEM_STACK, new ItemStack(AethelZero.SPORE_WARD),
                Component.translatable("jei.aethelzero.info.spore_ward"));
    }
}
