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

    /**
     * 名字交给语言文件格式化：%s 是源机壳的本地化名称。
     * 目前维护 en_us 与 zh_cn 两条键，不做任何字符串匹配。
     */
    public static MutableComponent displayName(Block source) {
        return Component.translatable("block.create_colorful_casing.glass_casing.name",
                source.getName());
    }
}
