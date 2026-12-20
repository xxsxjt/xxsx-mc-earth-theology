package com.xxsx.earth.theology.integration.jei;

import com.xxsx.earth.theology.EarthTheology;
import com.xxsx.earth.theology.TheologyConsecrationCatalog.ConsecrationRitual;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TheologyConsecrationJeiCategory implements IRecipeCategory<ConsecrationRitual> {
    public static final IRecipeType<ConsecrationRitual> TYPE =
            IRecipeType.create(EarthTheology.MODID, "pantheon_consecration", ConsecrationRitual.class);

    private final IDrawableStatic background;
    private final IDrawable icon;

    public TheologyConsecrationJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(172, 60);
        this.icon = guiHelper.createDrawableItemLike(EarthTheology.COVENANT_OBELISK.get());
    }

    private static ItemStack stackFor(String id) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        return (item == null || item == Items.AIR) ? ItemStack.EMPTY : new ItemStack(item, 1);
    }

    @Override public IRecipeType<ConsecrationRitual> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.earth_theology.category.consecration"); }
    @Override public int getWidth() { return background.getWidth(); }
    @Override public int getHeight() { return background.getHeight(); }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ConsecrationRitual ritual, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 18, 18)
                .add(stackFor(ritual.offeringId()))
                .setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 74, 18)
                .add(stackFor(ritual.altarId()))
                .setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.OUTPUT, 134, 18)
                .add(stackFor(ritual.outputId()))
                .setOutputSlotBackground();
    }

    @Override
    public void draw(ConsecrationRitual ritual, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        String altarKey = "block." + ritual.altarId().replace(':', '.');
        String title = Component.translatable(altarKey).getString();
        if (font.width(title) > 164) title = font.plainSubstrByWidth(title, 160) + "...";
        g.text(font, title, 4, 3, 0xFFFFD878);
        g.text(font, "->", 106, 23, 0xFF96E6FF);
        Component cost = ritual.sneakRequired()
                ? Component.translatable("jei.earth_theology.cost.sneak", ritual.pietyCost())
                : Component.translatable("jei.earth_theology.cost.normal", ritual.pietyCost());
        g.text(font, cost, 4, 46, 0xFFE6E6E6);
    }
}
