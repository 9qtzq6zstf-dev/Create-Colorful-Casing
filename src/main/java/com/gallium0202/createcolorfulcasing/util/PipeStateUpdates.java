package com.gallium0202.createcolorfulcasing.util;

import java.util.function.Supplier;

import com.simibubi.create.content.fluids.FluidTransportBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** 保留现有流动缓存顺序；调用方负责服务端判断及目标状态的连接策略。 */
public final class PipeStateUpdates {
    private PipeStateUpdates() {
    }

    public static void replace(Level level, BlockPos pos, BlockState target) {
        replace(level, pos, () -> target);
    }

    public static void replace(Level level, BlockPos pos, Supplier<BlockState> target) {
        FluidTransportBehaviour.cacheFlows(level, pos);
        level.setBlockAndUpdate(pos, target.get());
        FluidTransportBehaviour.loadFlows(level, pos);
    }
}
