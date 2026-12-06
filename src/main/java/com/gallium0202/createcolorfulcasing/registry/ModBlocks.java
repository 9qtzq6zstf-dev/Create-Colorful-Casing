package com.gallium0202.createcolorfulcasing.registry;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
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
            CreateColorfulCasing.BLOCKS.register("andesite_glass_casing",
                    () -> new GlassCasingBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)));

    public static final DeferredItem<BlockItem> ANDESITE_GLASS_CASING_ITEM =
            CreateColorfulCasing.ITEMS.registerSimpleBlockItem("andesite_glass_casing",
                    ANDESITE_GLASS_CASING);

    /** 触发类加载。 */
    public static void init() {
    }

    /**
     * 玻璃机壳 -> 源机壳。
     * 延迟到注册完成后解析，避免在 mod 构造期访问未绑定的 DeferredHolder。
     */
    public static Block sourceCasing(Block glassBlock) {
        if (glassBlock == ANDESITE_GLASS_CASING.get()) {
            return BuiltInRegistries.BLOCK.get(
                    ResourceLocation.fromNamespaceAndPath("create", "andesite_casing"));
        }
        return null;
    }
}
