package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.registry.CasingStyle;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.gallium0202.createcolorfulcasing.registry.EncasingVariants;
import com.gallium0202.createcolorfulcasing.registry.GlassCasingBlock;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 辉光机壳的所有体块都不采样方向性面阴影。 */
final class GlowShade {
    private GlowShade() {
    }

    static boolean isGlow(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof GlassCasingBlock glass) {
            return DynamicCasings.style(glass) == CasingStyle.GLOW;
        }
        var variant = EncasingVariants.get(block);
        return variant != null && DynamicCasings.style(variant.glass()) == CasingStyle.GLOW;
    }

    static BakedQuad withoutShade(BakedQuad quad) {
        if (!quad.isShade()) {
            return quad;
        }
        return new BakedQuad(quad.getVertices(), quad.getTintIndex(), quad.getDirection(),
                quad.getSprite(), false, quad.hasAmbientOcclusion());
    }
}
