package com.gallium0202.createcolorfulcasing.datagen;

import java.util.concurrent.CompletableFuture;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class ModDataGenerators {
    private ModDataGenerators() {
    }

    public static void gatherData(GatherDataEvent event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();
        ExistingFileHelper helper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

        generator.addProvider(event.includeClient(),
                new ModBlockStateProvider(output, helper));
        generator.addProvider(event.includeClient(),
                new ModItemModelProvider(output, helper));
        generator.addProvider(event.includeServer(),
                new ModRecipeProvider(output, lookup));
    }
}
