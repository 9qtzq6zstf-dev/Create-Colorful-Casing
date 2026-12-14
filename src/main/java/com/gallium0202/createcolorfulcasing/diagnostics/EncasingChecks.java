package com.gallium0202.createcolorfulcasing.diagnostics;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.compat.patina.PatinaConfigCompat;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.gallium0202.createcolorfulcasing.registry.EncasingVariants;
import com.gallium0202.createcolorfulcasing.registry.WeatheringCompat;
import com.gallium0202.createcolorfulcasing.registry.WeatheringCompat.Action;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** 开发世界启动时的目录与转换检查；不代表实际交互或渲染测试。 */
public final class EncasingChecks {
    private EncasingChecks() {
    }

    public static void verify(ServerStartedEvent event) {
        if (FMLEnvironment.production) {
            return;
        }
        verifyIndexes();
        if (ModList.get().isLoaded("createpatina")) {
            verifyCopperCasing();
        }
        int checked = 0;
        int failures = 0;
        for (var variant : EncasingVariants.all()) {
            if (!variant.pipe()) {
                continue;
            }
            for (Action action : Action.values()) {
                BlockState state = variant.block().defaultBlockState();
                var next = WeatheringCompat.transition(state, action);
                if (next.isEmpty()) {
                    continue;
                }
                checked++;
                var target = EncasingVariants.get(next.get().getBlock());
                if (target == null || target.kind() != variant.kind()
                        || state.getProperties().stream().anyMatch(p -> !next.get().hasProperty(p)
                                || !state.getValue(p).equals(next.get().getValue(p)))) {
                    failures++;
                }
            }
        }
        CreateColorfulCasing.LOGGER.info(
                "[WeatheringCompatTest] 氧化/刮除/涂蜡转换目标及属性检查: {} 条，失败 {}，自然氧化开关 {}",
                checked, failures, PatinaConfigCompat.naturalEnabled());
    }

    private static void verifyIndexes() {
        int failures = 0;
        for (var variant : EncasingVariants.all()) {
            if (EncasingVariants.get(variant.block()) != variant
                    || EncasingVariants.find(variant.source(), variant.glass(), variant.kind()) != variant) {
                failures++;
            }
        }
        for (var glass : DynamicCasings.SOURCE_IDS.keySet()) {
            Block source = DynamicCasings.source(glass);
            if (source != null && DynamicCasings.glassForSource(source) != glass
                    && DynamicCasings.style(glass) == com.gallium0202.createcolorfulcasing.registry.CasingStyle.NORMAL) {
                failures++;
            }
        }
        CreateColorfulCasing.LOGGER.info("[EncasingIndexTest] 变体查询及机壳反向索引检查：失败 {}", failures);
    }

    private static void verifyCopperCasing() {
        Block copperGlass = DynamicCasings.glassForSource(com.simibubi.create.AllBlocks.COPPER_CASING.get());
        boolean valid = copperGlass != null;
        if (valid) {
            BlockState cursor = copperGlass.defaultBlockState();
            valid = cursor.isRandomlyTicking();
            for (int stage = 0; stage < 3; stage++) {
                var next = WeatheringCompat.transition(cursor, Action.NEXT);
                if (next.isEmpty()) {
                    valid = false;
                    break;
                }
                cursor = next.get();
            }
            var waxed = WeatheringCompat.transition(copperGlass.defaultBlockState(), Action.WAX);
            valid &= waxed.isPresent() && WeatheringCompat.transition(waxed.get(), Action.UNWAX)
                    .map(s -> s.getBlock() == copperGlass).orElse(false);
        }
        CreateColorfulCasing.LOGGER.info(
                "[WeatheringCompatTest] Create 铜玻璃机壳：随机刻/三阶段氧化/涂蜡还原 {}", valid ? "通过" : "失败");
    }
}
