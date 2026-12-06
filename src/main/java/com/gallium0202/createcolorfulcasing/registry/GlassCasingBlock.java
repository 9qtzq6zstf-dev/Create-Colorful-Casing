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
     * 在源机壳本地化名称里把「机壳 / 機殼 / Casing」替换成玻璃版本，
     * 得到「安山玻璃机壳」这种词中形式。
     * 未识别的语言形态回退到语言文件的「玻璃%s」格式。
     */
    private static final String[][] CASING_WORDS = {
            {"机壳", "玻璃机壳"},
            {"機殼", "玻璃機殼"},
            {"Casing", "Glass Casing"},
            {"casing", "glass casing"},
    };

    public static MutableComponent displayName(Block source) {
        String name = source.getName().getString();
        for (String[] pair : CASING_WORDS) {
            if (name.contains(pair[0])) {
                return Component.literal(name.replace(pair[0], pair[1]));
            }
        }
        return Component.translatable("block.create_colorful_casing.glass_casing.name",
                source.getName());
    }
}
