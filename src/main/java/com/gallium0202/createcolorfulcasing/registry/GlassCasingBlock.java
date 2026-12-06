package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 玻璃机壳方块：与普通玻璃一样，同种方块相邻时跳过接触面的渲染，
 * 避免透过玻璃看到内部面。
 */
public class GlassCasingBlock extends Block {
    public GlassCasingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.is(this) || super.skipRendering(state, adjacentState, side);
    }
}
