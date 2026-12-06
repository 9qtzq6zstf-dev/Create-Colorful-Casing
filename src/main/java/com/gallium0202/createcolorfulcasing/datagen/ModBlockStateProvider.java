package com.gallium0202.createcolorfulcasing.datagen;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, CreateColorfulCasing.MODID, helper);
    }

    @Override
    protected void registerStatesAndModels() {
        // 在这里为方块注册 blockstate / 模型，例如：
        // simpleBlock(ModBlocks.SOME_BLOCK.get());
    }
}
