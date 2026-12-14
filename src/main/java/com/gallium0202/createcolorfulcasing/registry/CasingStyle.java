package com.gallium0202.createcolorfulcasing.registry;

/** 玻璃机壳的外观样式；两种样式共享同一个来源与配置。 */
public enum CasingStyle {
    NORMAL(""),
    CLEAR("clear_");

    private final String prefix;

    CasingStyle(String prefix) {
        this.prefix = prefix;
    }

    public String prefix() {
        return prefix;
    }

    public boolean clear() {
        return this == CLEAR;
    }
}
