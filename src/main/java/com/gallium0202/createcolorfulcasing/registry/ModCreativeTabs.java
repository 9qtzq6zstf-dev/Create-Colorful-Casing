package com.gallium0202.createcolorfulcasing.registry;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    private ModCreativeTabs() {
    }

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateColorfulCasing.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GLASS_CASINGS =
            TABS.register("glass_casings", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_colorful_casing.glass_casings"))
                    .icon(() -> DynamicCasings.ITEMS.isEmpty()
                            ? new ItemStack(Blocks.GLASS)
                            : new ItemStack(DynamicCasings.ITEMS.get(0).get()))
                    .displayItems((params, output) -> {
                        for (Block glass : DynamicCasings.activeSources().keySet()) {
                            output.accept(new ItemStack(glass));
                        }
                    })
                    .build());
}
