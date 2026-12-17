package com.gallium0202.createcolorfulcasing.registry;

/** 玻璃机壳的外观样式；所有样式共享来源、角厚配置和注册流程。 */
public enum CasingStyle {
    NORMAL("", "", "", false),
    WHITE_STAINED("white_stained_", "白色染色", "White Stained", true),
    LIGHT_GRAY_STAINED("light_gray_stained_", "淡灰色染色", "Light Gray Stained", true),
    GRAY_STAINED("gray_stained_", "灰色染色", "Gray Stained", true),
    BLACK_STAINED("black_stained_", "黑色染色", "Black Stained", true),
    BROWN_STAINED("brown_stained_", "棕色染色", "Brown Stained", true),
    RED_STAINED("red_stained_", "红色染色", "Red Stained", true),
    ORANGE_STAINED("orange_stained_", "橙色染色", "Orange Stained", true),
    YELLOW_STAINED("yellow_stained_", "黄色染色", "Yellow Stained", true),
    LIME_STAINED("lime_stained_", "黄绿色染色", "Lime Stained", true),
    GREEN_STAINED("green_stained_", "绿色染色", "Green Stained", true),
    CYAN_STAINED("cyan_stained_", "青色染色", "Cyan Stained", true),
    LIGHT_BLUE_STAINED("light_blue_stained_", "淡蓝色染色", "Light Blue Stained", true),
    BLUE_STAINED("blue_stained_", "蓝色染色", "Blue Stained", true),
    PURPLE_STAINED("purple_stained_", "紫色染色", "Purple Stained", true),
    MAGENTA_STAINED("magenta_stained_", "品红色染色", "Magenta Stained", true),
    PINK_STAINED("pink_stained_", "粉红色染色", "Pink Stained", true),
    TINTED("tinted_", "遮光", "Tinted", true),
    CLEAR("clear_", "", "", false),
    GLOW("nixie_", "辉光", "Nixie", true);

    private final String prefix;
    private final String displayNameZh;
    private final String displayNameEn;
    private final boolean translucent;

    CasingStyle(String prefix, String displayNameZh, String displayNameEn, boolean translucent) {
        this.prefix = prefix;
        this.displayNameZh = displayNameZh;
        this.displayNameEn = displayNameEn;
        this.translucent = translucent;
    }

    public String prefix() {
        return prefix;
    }

    public String plainTexture() {
        return prefix + "glass.png";
    }

    public String connectedTexture() {
        return prefix + "glass_connected.png";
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

    public boolean stained() {
        return !displayNameZh.isEmpty();
    }

    public String displayNameZh() {
        return displayNameZh;
    }

    public String displayNameEn() {
        return displayNameEn;
    }

    public boolean glow() {
        return this == GLOW;
    }

    public String registrySuffix() {
        return this == NORMAL ? "_glass_casing" : "_" + prefix + "glass_casing";
    }
}
