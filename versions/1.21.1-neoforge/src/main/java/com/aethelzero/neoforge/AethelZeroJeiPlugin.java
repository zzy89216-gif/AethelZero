// SPDX-License-Identifier: LGPL-3.0-only
package com.aethelzero.neoforge;

import com.aethelzero.AethelZero;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** JEI 可选插件（NeoForge）：与 Fabric 版相同的信息页，compileOnly 不硬依赖。 */
@JeiPlugin
public class AethelZeroJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return AethelZero.id("jei_plugin");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(new ItemStack(AethelZero.CORRIDOR_ALTAR.get()),
                Component.translatable("jei.aethelzero.info.corridor_altar"));
        registration.addIngredientInfo(new ItemStack(AethelZero.RUIN_COMPASS.get()),
                Component.translatable("jei.aethelzero.info.ruin_compass"));
        registration.addIngredientInfo(new ItemStack(AethelZero.SPORE_WARD.get()),
                Component.translatable("jei.aethelzero.info.spore_ward"));
    }
}
