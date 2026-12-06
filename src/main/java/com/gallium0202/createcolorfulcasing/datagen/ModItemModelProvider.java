package com.gallium0202.createcolorfulcasing.datagen;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, CreateColorfulCasing.MODID, helper);
    }

    @Override
    protected void registerModels() {
        // 在这里为物品注册模型，例如：
        // basicItem(ModItems.SOME_ITEM.get());
    }
}
