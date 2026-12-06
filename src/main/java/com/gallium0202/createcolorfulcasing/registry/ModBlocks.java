package com.gallium0202.createcolorfulcasing.registry;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class ModBlocks {
    private ModBlocks() {
    }

    /**
     * 第一步的静态测试方块：安山玻璃机壳。
     * 后续接入自动注册后，这个会被自动生成的方块取代（保留作为对照）。
     */
    public static final DeferredBlock<Block> ANDESITE_GLASS_CASING =
            CreateColorfulCasing.BLOCKS.registerSimpleBlock("andesite_glass_casing",
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS));

    public static final DeferredItem<net.minecraft.world.item.BlockItem> ANDESITE_GLASS_CASING_ITEM =
            CreateColorfulCasing.ITEMS.registerSimpleBlockItem("andesite_glass_casing",
                    ANDESITE_GLASS_CASING);

    /** 触发类加载。 */
    public static void init() {
    }
}
