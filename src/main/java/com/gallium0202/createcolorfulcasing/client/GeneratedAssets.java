package com.gallium0202.createcolorfulcasing.client;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.resources.ResourceLocation;

/** 各资源生成器共用的路径和 UTF-8 编码规则。 */
final class GeneratedAssets {
    private GeneratedAssets() {
    }

    static void put(Map<ResourceLocation, byte[]> map, String path, String json) {
        map.put(ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, path),
                json.getBytes(StandardCharsets.UTF_8));
    }
}
