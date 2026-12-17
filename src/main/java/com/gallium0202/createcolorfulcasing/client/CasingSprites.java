package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class CasingSprites {
    private CasingSprites() {
    }

    public static ResourceLocation plain(Block source, String label) {
        return plain(source, label, com.gallium0202.createcolorfulcasing.registry.CasingStyle.NORMAL);
    }

    public static ResourceLocation plain(Block source, String label,
                                         com.gallium0202.createcolorfulcasing.registry.CasingStyle style) {
        return id(source, label + "_" + style.prefix() + "glass");
    }

    public static ResourceLocation connected(Block source, String label) {
        return connected(source, label,
                com.gallium0202.createcolorfulcasing.registry.CasingStyle.NORMAL);
    }

    public static ResourceLocation connected(Block source, String label,
                                              com.gallium0202.createcolorfulcasing.registry.CasingStyle style) {
        return id(source, label + "_" + style.prefix() + "glass_connected");
    }

    /** 辉光机壳按颜色生成的染色辉光层 sprite。 */
    public static ResourceLocation glowColor(Block source, String label, int color, boolean connected) {
        DyeColor dye = DyeColor.byId(color - 1);
        return id(source, label + "_" + dye.getName() + "_nixie_glass" + (connected ? "_connected" : ""));
    }

    /** 套壳齿轮侧面直接使用来源机壳 encased_cogwheel_side 原素材，不再叠蒙版。 */
    public static ResourceLocation encasedSide(Block source) {
        ResourceLocation id = EncasedTextures.side(source, false);
        return id != null ? id : ResourceLocation.fromNamespaceAndPath("create",
                "block/andesite_encased_cogwheel_side");
    }

    public static ResourceLocation encasedSideConnected(Block source) {
        ResourceLocation id = EncasedTextures.side(source, true);
        return id != null ? id : ResourceLocation.fromNamespaceAndPath("create",
                "block/andesite_encased_cogwheel_side_connected");
    }

    private static ResourceLocation id(Block source, String suffix) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(source);
        return ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                "block/generated/" + key.getNamespace() + "_" + key.getPath() + "_" + suffix);
    }
}
