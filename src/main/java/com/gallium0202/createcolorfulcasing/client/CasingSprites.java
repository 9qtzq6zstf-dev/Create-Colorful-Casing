package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 合成 sprite 的命名规则。 */
@OnlyIn(Dist.CLIENT)
public final class CasingSprites {
    private CasingSprites() {
    }

    public static ResourceLocation plain(Block source, String group) {
        return generated(source, group, "_glass");
    }

    public static ResourceLocation connected(Block source, String group) {
        return generated(source, group, "_glass_connected");
    }

    private static ResourceLocation generated(Block block, String group, String suffix) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                "block/generated/" + id.getNamespace() + "_" + id.getPath()
                        + "_" + group + suffix);
    }
}
