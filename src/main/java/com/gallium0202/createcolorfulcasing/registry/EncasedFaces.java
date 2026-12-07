package com.gallium0202.createcolorfulcasing.registry;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 判断套壳方块某个方向的面是否被模型完整覆盖。 */
public final class EncasedFaces {
    private EncasedFaces() {
    }

    public static boolean isFullFace(BlockState state, Direction face) {
        Block block = state.getBlock();
        if (block instanceof EncasedShaftBlock) {
            // 轴：端面有孔，侧面完整
            return face.getAxis() != state.getValue(RotatedPillarKineticBlock.AXIS);
        }
        if (block instanceof EncasedCogwheelBlock) {
            // 齿轮/大齿轮：侧面默认不剔除；只有没开传动轴的端面可剔除
            if (face.getAxis() != state.getValue(EncasedCogwheelBlock.AXIS)) {
                return false;
            }
            boolean top = state.getValue(EncasedCogwheelBlock.TOP_SHAFT);
            boolean bottom = state.getValue(EncasedCogwheelBlock.BOTTOM_SHAFT);
            return face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? !top : !bottom;
        }
        // 普通机壳是完整立方体
        return true;
    }
}
