package com.electromagictools.compat;

import com.electromagictools.EMTDataMaps;
import com.electromagictools.EMTRegistry;
import com.electromagictools.ElectroMagicTools;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCrystalAccess;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * JEI: an Essentia Generator category built from the synced {@code essentia_generator} data map (which essentia each
 * generator burns and what it gives), the Ethereal Processor as a smelting catalyst, and information pages for the
 * items that come from drops, chest loot or an in-world mechanic. Arcane, crucible and infusion recipes are
 * Thaumaturge's own types, which its plugin shows. Loaded only with JEI.
 */
@JeiPlugin
public final class EMTJeiPlugin implements IModPlugin {
    public record Generator(Block block, ItemStack essentia, EMTDataMaps.EssentiaGenerator spec) {}

    static final IRecipeType<Generator> ESSENTIA_GENERATOR = IRecipeType.create(ElectroMagicTools.id("essentia_generator"), Generator.class);

    private static final String[] INFO = {"lightning_summoner", "one_ring", "the_legend", "electric_cloud", "ethereal_processor"};

    @Override
    public Identifier getPluginUid() {
        return ElectroMagicTools.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new GeneratorCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(RecipeTypes.SMELTING, EMTRegistry.ETHEREAL_PROCESSOR.get());
        BuiltInRegistries.BLOCK.getDataMap(EMTDataMaps.ESSENTIA_GENERATOR).keySet().forEach(key ->
                BuiltInRegistries.BLOCK.getOptional(key).ifPresent(block -> registration.addCraftingStation(ESSENTIA_GENERATOR, block)));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<Generator> generators = new ArrayList<>();
        var level = Minecraft.getInstance().level;
        if (level != null) {
            var aspects = level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY);
            BuiltInRegistries.BLOCK.getDataMap(EMTDataMaps.ESSENTIA_GENERATOR).forEach((key, spec) ->
                    BuiltInRegistries.BLOCK.getOptional(key).ifPresent(block -> aspects.get(spec.aspect()).ifPresent(aspect ->
                            generators.add(new Generator(block, EssentiaCrystalAccess.create(aspect, 1), spec)))));
        }
        registration.addRecipes(ESSENTIA_GENERATOR, generators);

        for (String name : INFO) {
            BuiltInRegistries.ITEM.getOptional(ElectroMagicTools.id(name)).ifPresent(item ->
                    registration.addIngredientInfo(item, Component.translatable("jei.electromagictools.info." + name)));
        }
    }

    private static final class GeneratorCategory extends AbstractRecipeCategory<Generator> {
        GeneratorCategory(IGuiHelper gui) {
            super(ESSENTIA_GENERATOR, Component.translatable("jei.electromagictools.essentia_generator"),
                    gui.createDrawableItemLike(EMTRegistry.POTENTIA_GENERATOR.get()), 140, 46);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Generator recipe, IFocusGroup focuses) {
            builder.addInputSlot(4, 5).setStandardSlotBackground().add(recipe.essentia());
            builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 40, 5).add(recipe.block());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, Generator recipe, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(62, 5);
            builder.addText(Component.translatable("jei.electromagictools.essentia_generator.fe",
                    String.format("%,d", recipe.spec().fePerEssentia())), 140, 10).setPosition(0, 26).setColor(0xFF404040);
            builder.addText(Component.translatable("jei.electromagictools.essentia_generator.rate",
                    recipe.spec().output()), 140, 10).setPosition(0, 36).setColor(0xFF707070);
        }
    }
}
