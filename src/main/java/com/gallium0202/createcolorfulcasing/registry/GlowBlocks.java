package com.gallium0202.createcolorfulcasing.registry;

import java.util.function.Supplier;

import com.gallium0202.createcolorfulcasing.registry.EncasedVariants;
import com.gallium0202.createcolorfulcasing.registry.GlassCasingBlock;
import com.gallium0202.createcolorfulcasing.registry.GlassPipes;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** 仅辉光样式使用的颜色属性方块类型；不注册新方块 ID。 */
public final class GlowBlocks {
    private GlowBlocks() {
    }

    public static class Casing extends GlassCasingBlock {
        public Casing(BlockBehaviour.Properties properties, ResourceLocation sourceId) {
            super(properties, sourceId, CasingStyle.GLOW);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }

    public static class Shaft extends EncasedVariants.GlassEncasedShaftBlock {
        public Shaft(BlockBehaviour.Properties properties, Supplier<Block> casing) {
            super(properties, casing);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }

    public static class Cogwheel extends EncasedVariants.GlassEncasedCogwheelBlock {
        public Cogwheel(BlockBehaviour.Properties properties, boolean large, Supplier<Block> casing) {
            super(properties, large, casing);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }

    public static class Pipe extends GlassPipes.GlassEncasedPipeBlock {
        public Pipe(BlockBehaviour.Properties properties, Supplier<Block> casing) {
            super(properties, casing);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }

    public static class WindowPipe extends GlassPipes.GlassEncasedWindowPipeBlock {
        public WindowPipe(BlockBehaviour.Properties properties, Supplier<Block> casing) {
            super(properties, casing);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }
}
