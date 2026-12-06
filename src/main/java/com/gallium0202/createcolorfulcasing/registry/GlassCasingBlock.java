package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;

/** 玻璃机壳：继承原版玻璃行为，名字按源机壳翻译名派生。 */
public class GlassCasingBlock extends TransparentBlock {
    private final ResourceLocation sourceId;

    public GlassCasingBlock(Properties properties, ResourceLocation sourceId) {
        super(properties);
        this.sourceId = sourceId;
    }

    public ResourceLocation sourceId() {
        return sourceId;
    }

    public Block source() {
        return BuiltInRegistries.BLOCK.get(sourceId);
    }

    @Override
    public MutableComponent getName() {
        return displayName(sourceId);
    }

    public static MutableComponent displayName(ResourceLocation sourceId) {
        Block source = BuiltInRegistries.BLOCK.get(sourceId);
        String name = source != null ? source.getName().getString() : sourceId.getPath();
        String[][] words = {
                {"机壳", "玻璃机壳"},
                {"機殼", "玻璃機殼"},
                {"Casing", "Glass Casing"},
                {"casing", "glass casing"},
        };
        for (String[] pair : words) {
            if (name.contains(pair[0])) {
                return Component.literal(name.replace(pair[0], pair[1]));
            }
        }
        return Component.translatable("block.create_colorful_casing.glass_casing.name",
                source != null ? source.getName() : Component.literal(name));
    }
}
