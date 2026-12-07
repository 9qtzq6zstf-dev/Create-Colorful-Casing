package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class CasingSprites {
    private CasingSprites() {
    }

    public static ResourceLocation plain(Block source, String label) {
        return id(source, label + "_glass");
    }

    public static ResourceLocation connected(Block source, String label) {
        return id(source, label + "_glass_connected");
    }

    public static ResourceLocation encasedSide(Block source) {
        return id(source, "encased_side_glass");
    }

    public static ResourceLocation encasedSideConnected(Block source) {
        return id(source, "encased_side_glass_connected");
    }

    private static ResourceLocation id(Block source, String suffix) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(source);
        return ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                "block/generated/" + key.getNamespace() + "_" + key.getPath() + "_" + suffix);
    }
}
