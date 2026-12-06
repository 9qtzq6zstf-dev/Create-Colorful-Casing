package com.gallium0202.createcolorfulcasing.datagen;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeProvider;

public class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output,
                             CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(net.minecraft.data.recipes.RecipeOutput recipeOutput) {
        // 在这里添加配方，例如：
        // ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ...)...
    }
}
