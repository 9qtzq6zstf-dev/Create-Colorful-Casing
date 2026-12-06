package com.gallium0202.createcolorfulcasing;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    private ModTags() {
    }

    public static final class Blocks {
        /** 采样黑名单：即使带 c:casings 也不采样。数据包可追加。 */
        public static final TagKey<Block> SAMPLING_BLACKLIST = TagKey.create(
                Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                        "sampling_blacklist"));

        private Blocks() {
        }
    }
}
