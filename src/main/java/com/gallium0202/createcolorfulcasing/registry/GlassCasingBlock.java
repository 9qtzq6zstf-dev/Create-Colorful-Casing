package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;

/**
 * 玻璃机壳：继承原版玻璃的渲染/光照行为，名字由源机壳翻译名派生。
 */
public class GlassCasingBlock extends TransparentBlock {
    private final Block source;

    public GlassCasingBlock(Properties properties, Block source) {
        super(properties);
        this.source = source;
    }

    public Block source() {
        return source;
    }

    @Override
    public MutableComponent getName() {
        return displayName(source);
    }

    /** 安山机壳 -> 安山玻璃机壳；Andesite Casing -> Andesite Glass Casing */
    public static MutableComponent displayName(Block source) {
        String name = source.getName().getString();
        if (name.contains("机壳")) {
            name = name.replace("机壳", "玻璃机壳");
        } else if (name.contains("Casing")) {
            name = name.replace("Casing", "Glass Casing");
        } else if (name.contains("casing")) {
            name = name.replace("casing", "glass casing");
        } else {
            name = name + " Glass Casing";
        }
        return Component.literal(name);
    }
}
