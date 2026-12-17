package com.gallium0202.createcolorfulcasing.registry;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** 数据映射更新后发布只读除蜡反向索引；首次更新前保留实时查询。 */
public final class WaxingLookup {
    private static volatile Map<Block, Block> unwaxed;

    private WaxingLookup() {
    }

    /** 单机两侧共用此缓存；清理后允许实时查询，无需依赖另一侧再次触发更新。 */
    public static void invalidate() {
        unwaxed = null;
    }

    public static void stopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        invalidate();
    }

    public static void updated(DataMapsUpdatedEvent event) {
        event.ifRegistry(Registries.BLOCK, registry -> {
            Map<Block, Block> next = new IdentityHashMap<>();
            for (Block block : registry) {
                var wax = block.builtInRegistryHolder().getData(NeoForgeDataMaps.WAXABLES);
                if (wax != null) {
                    // 与原先注册表 findFirst 一致，存在重复目标时保留第一个。
                    next.putIfAbsent(wax.waxed(), block);
                }
            }
            unwaxed = java.util.Collections.unmodifiableMap(next);
        });
    }

    public static Optional<Block> unwaxed(Block source) {
        Map<Block, Block> snapshot = unwaxed;
        if (snapshot != null) {
            return Optional.ofNullable(snapshot.get(source));
        }
        return BuiltInRegistries.BLOCK.stream().filter(block -> {
            var wax = block.builtInRegistryHolder().getData(NeoForgeDataMaps.WAXABLES);
            return wax != null && wax.waxed() == source;
        }).findFirst();
    }
}
