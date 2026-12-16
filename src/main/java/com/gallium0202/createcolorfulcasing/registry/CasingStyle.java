package com.gallium0202.createcolorfulcasing.registry;

/** 玻璃机壳的外观样式；两种样式共享同一个来源与配置。 */
public enum CasingStyle {
    NORMAL("", "glass.png", "glass_connected.png", false),
    CLEAR("clear_", "clear_glass.png", "clear_glass_connected.png", false),
    WHITE_STAINED("white_stained_", "white_stained_glass.png",
            "white_stained_glass_connected.png", true);

    private final String prefix;
    private final String plainTexture;
    private final String connectedTexture;
    private final boolean translucent;

    CasingStyle(String prefix, String plainTexture, String connectedTexture, boolean translucent) {
        this.prefix = prefix;
        this.plainTexture = plainTexture;
        this.connectedTexture = connectedTexture;
        this.translucent = translucent;
    }

    public String prefix() {
        return prefix;
    }

    public String plainTexture() {
        return plainTexture;
    }

    public String connectedTexture() {
        return connectedTexture;
    }

    public boolean translucent() {
        return translucent;
    }

    public String renderType() {
        return translucent ? "minecraft:translucent" : "minecraft:cutout_mipped";
    }

    public boolean clear() {
        return this == CLEAR;
    }
}
