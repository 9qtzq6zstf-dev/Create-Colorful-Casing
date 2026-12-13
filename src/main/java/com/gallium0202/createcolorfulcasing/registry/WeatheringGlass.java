package com.gallium0202.createcolorfulcasing.registry;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;

/** 玻璃变体的氧化阶段与转换目标来自其来源目录。 */
public interface WeatheringGlass extends WeatheringCopper {
    @Override
    default WeatherState getAge() {
        return WeatheringCompat.age(((net.minecraft.world.level.block.Block) this).defaultBlockState());
    }

    @Override
    default Optional<BlockState> getNext(BlockState state) {
        return WeatheringCompat.transition(state, WeatheringCompat.Action.NEXT);
    }

    @Override
    default void changeOverTime(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (getNext(state).isEmpty() || !WeatheringCompat.naturalEnabled() || random.nextFloat() >= 0.05688889f) {
            return;
        }
        getNextState(state, level, pos, random).ifPresent(target -> {
            var variant = EncasingVariants.get(state.getBlock());
            if (variant != null && variant.pipe()) {
                com.simibubi.create.content.fluids.FluidTransportBehaviour.cacheFlows(level, pos);
            }
            level.setBlockAndUpdate(pos, target);
            if (variant != null && variant.pipe()) {
                com.simibubi.create.content.fluids.FluidTransportBehaviour.loadFlows(level, pos);
            }
        });
    }
}
