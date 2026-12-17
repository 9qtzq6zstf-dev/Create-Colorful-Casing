package com.gallium0202.createcolorfulcasing.client;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/** 单次生成/烘焙阶段私有的来源解析缓存，不跨资源重载或注册阶段共享。 */
final class CasingSourceCache {
    private final Map<Block, CasingFaces> faces = new IdentityHashMap<>();
    private final Map<Block, ResourceLocation> openings = new IdentityHashMap<>();
    private final Map<Block, ResourceLocation> sides = new IdentityHashMap<>();
    private final Map<Block, ResourceLocation> connectedSides = new IdentityHashMap<>();

    CasingFaces faces(Block source) {
        return faces.computeIfAbsent(source, CasingFaces::resolve);
    }

    ResourceLocation opening(Block source) {
        return openings.computeIfAbsent(source, EncasedTextures::gearbox);
    }

    ResourceLocation side(Block source) {
        return sides.computeIfAbsent(source, CasingSprites::encasedSide);
    }

    ResourceLocation connectedSide(Block source) {
        return connectedSides.computeIfAbsent(source, CasingSprites::encasedSideConnected);
    }
}
