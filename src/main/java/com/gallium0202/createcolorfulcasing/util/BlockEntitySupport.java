package com.gallium0202.createcolorfulcasing.util;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** 在 common setup 的串行工作中批量扩展，不覆盖其他模组已有的支持方块。 */
public final class BlockEntitySupport {
    private BlockEntitySupport() {
    }

    public static void addAll(BlockEntityType<?> type, Collection<Block> blocks) {
        if (blocks.isEmpty()) {
            return;
        }
        try {
            var field = BlockEntityType.class.getDeclaredField("validBlocks");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            Set<Block> current = (Set<Block>) field.get(type);
            Set<Block> merged = new HashSet<>(current);
            if (merged.addAll(blocks)) {
                field.set(type, java.util.Collections.unmodifiableSet(merged));
            }
        } catch (ReflectiveOperationException e) {
            CreateColorfulCasing.LOGGER.warn("[BlockEntitySupport] 无法扩展 {} 的支持方块，共 {} 个", type, blocks.size(), e);
        }
    }
}
