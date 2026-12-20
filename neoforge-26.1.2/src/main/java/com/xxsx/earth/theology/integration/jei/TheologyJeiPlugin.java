package com.xxsx.earth.theology.integration.jei;

import com.xxsx.earth.theology.EarthTheology;
import com.xxsx.earth.theology.TheologyConsecrationCatalog;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class TheologyJeiPlugin implements IModPlugin {
    private static final Identifier UID = EarthTheology.id("jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new TheologyConsecrationJeiCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TheologyConsecrationJeiCategory.TYPE, TheologyConsecrationCatalog.all());
        registration.addItemStackInfo(
                new ItemStack(EarthTheology.SHRINE_ALTAR.get()),
                Component.translatable("jei.earth_theology.info.shrine_altar").withStyle(ChatFormatting.GOLD)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthTheology.COVENANT_OBELISK.get()),
                Component.translatable("jei.earth_theology.info.covenant_obelisk").withStyle(ChatFormatting.GOLD)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthTheology.ABYSSAL_TIDE_BRAZIER.get()),
                Component.translatable("jei.earth_theology.info.abyssal_brazier").withStyle(ChatFormatting.AQUA)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthTheology.HERESY_RIFT_ANCHOR.get()),
                Component.translatable("jei.earth_theology.info.rift_anchor").withStyle(ChatFormatting.LIGHT_PURPLE)
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(TheologyConsecrationJeiCategory.TYPE, EarthTheology.COVENANT_OBELISK.get());
        registration.addCraftingStation(TheologyConsecrationJeiCategory.TYPE, EarthTheology.ABYSSAL_TIDE_BRAZIER.get());
        registration.addCraftingStation(TheologyConsecrationJeiCategory.TYPE, EarthTheology.HERESY_RIFT_ANCHOR.get());
    }
}
