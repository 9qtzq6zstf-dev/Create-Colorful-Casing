package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;

/** 套壳变体与普通玻璃共用同一套派生名称，Jade 和物品提示都走这里。 */
public final class EncasingNames {
    private EncasingNames() {
    }

    public static MutableComponent name(Block block) {
        EncasingVariants.Variant variant = EncasingVariants.get(block);
        if (variant == null) {
            return Component.translatable(block.getDescriptionId());
        }
        Component casing = GlassCasingBlock.styledName(
                DynamicCasings.sourceId(variant.glass()), DynamicCasings.style(variant.glass()));
        return Component.translatable("block.create_colorful_casing.encased_name",
                casing, variant.source().getName());
    }
}
