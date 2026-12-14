package com.gallium0202.createcolorfulcasing.util;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** 复制两个方块状态共有的属性，不重算连接或推断额外属性。 */
public final class BlockStateProperties {
    private BlockStateProperties() {
    }

    public static BlockState copy(BlockState from, BlockState to) {
        for (Property<?> property : from.getProperties()) {
            if (to.hasProperty(property)) {
                to = copyProperty(from, to, property);
            }
        }
        return to;
    }

    private static <T extends Comparable<T>> BlockState copyProperty(BlockState from, BlockState to, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }
}
