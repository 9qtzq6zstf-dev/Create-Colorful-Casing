package com.gallium0202.createcolorfulcasing.registry;

import java.util.Optional;

import com.gallium0202.createcolorfulcasing.util.BlockStateProperties;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** 将来源的 NeoForge 氧化/打蜡关系提升到独立玻璃变体，不猜测注册名。 */
public final class WeatheringCompat {
    public enum Action { NEXT, PREVIOUS, WAX, UNWAX }

    private WeatheringCompat() {
    }

    /** 实时读取来源关系；不缓存数据包加载前或重载前的映射。 */
    public static Optional<Block> transform(Block source, Action action) {
        return switch (action) {
            case NEXT -> WeatheringCopper.getNext(source);
            case PREVIOUS -> WeatheringCopper.getPrevious(source);
            case WAX -> Optional.ofNullable(source.builtInRegistryHolder().getData(NeoForgeDataMaps.WAXABLES))
                    .map(value -> value.waxed());
            case UNWAX -> BuiltInRegistries.BLOCK.stream().filter(block -> {
                var wax = block.builtInRegistryHolder().getData(NeoForgeDataMaps.WAXABLES);
                return wax != null && wax.waxed() == source;
            }).findFirst();
        };
    }

    /** 优先操作外层机壳；无可用机壳转换时操作内部来源。目标必须已注册。 */
    public static Optional<BlockState> transition(BlockState state, Action action) {
        return transition(state, action, true);
    }

    /** 仅转换外层机壳，不回退修改内部管道。 */
    public static Optional<BlockState> transitionCasing(BlockState state, Action action) {
        return transition(state, action, false);
    }

    private static Optional<BlockState> transition(BlockState state, Action action, boolean includePipe) {
        var variant = EncasingVariants.get(state.getBlock());
        Block casing = variant == null ? DynamicCasings.source(state.getBlock())
                : DynamicCasings.source(variant.glass());
        if (casing == null) {
            return Optional.empty();
        }
        var casingTarget = transform(casing, action);
        if (casingTarget.isPresent()) {
            Block glass = DynamicCasings.glassForSource(casingTarget.get());
            if (glass != null) {
                if (variant == null) {
                    return Optional.of(BlockStateProperties.copy(state, glass.defaultBlockState()));
                }
                var target = EncasingVariants.find(variant.source(), glass, variant.kind());
                if (target != null) {
                    return Optional.of(BlockStateProperties.copy(state, target.block().defaultBlockState()));
                }
            }
        }
        if (includePipe && variant != null && variant.pipe()) {
            var sourceTarget = transform(variant.source(), action);
            if (sourceTarget.isPresent()) {
                return Optional.ofNullable(EncasingVariants.find(sourceTarget.get(), variant.glass(), variant.kind()))
                        .map(v -> BlockStateProperties.copy(state, v.block().defaultBlockState()));
            }
        }
        return Optional.empty();
    }

    public static WeatheringCopper.WeatherState age(BlockState state) {
        var variant = EncasingVariants.get(state.getBlock());
        Block source = variant == null ? DynamicCasings.source(state.getBlock()) : DynamicCasings.source(variant.glass());
        if (source instanceof WeatheringCopper copper) {
            return copper.getAge();
        }
        if (variant != null && variant.source() instanceof WeatheringCopper copper) {
            return copper.getAge();
        }
        return WeatheringCopper.WeatherState.UNAFFECTED;
    }
}
