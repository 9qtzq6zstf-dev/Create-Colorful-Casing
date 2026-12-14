package com.gallium0202.createcolorfulcasing.registry;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** 将来源的 NeoForge 氧化/打蜡关系提升到独立玻璃变体，不猜测注册名。 */
public final class WeatheringCompat {
    public enum Action { NEXT, PREVIOUS, WAX, UNWAX }

    private WeatheringCompat() {
    }

    /** 返回时钟界面使用的来源；只接受有完整氧化/涂蜡关系的外层机壳。 */
    public static Block clockSource(BlockState state) {
        var variant = EncasingVariants.get(state.getBlock());
        Block source = variant == null ? DynamicCasings.source(state.getBlock())
                : DynamicCasings.source(variant.glass());
        if (source == null) {
            return null;
        }
        try {
            Class<?> patina = Class.forName("io.github.mechtasnezhevna.createpatina.block.PatinaBlock");
            if (!patina.isInstance(source)) {
                return null;
            }
            return java.util.Arrays.stream(Action.values()).anyMatch(a -> transform(source, a).isPresent())
                    ? source : null;
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    public static void applyClock(net.minecraft.server.level.ServerPlayer player, BlockPos pos,
            net.minecraft.world.item.ItemStack clock, int row, int value) {
        BlockState original = player.level().getBlockState(pos);
        BlockState target = original;
        if (row == -1) {
            target = transition(original, Action.NEXT, false).orElse(original);
        } else {
            if (row < 0 || row > 1 || value < 0 || value > 3) {
                return;
            }
            target = transition(target, Action.UNWAX, false).orElse(target);
            for (int i = 0; i < 3; i++) {
                target = transition(target, Action.PREVIOUS, false).orElse(target);
            }
            for (int i = 0; i < value; i++) {
                var next = transition(target, Action.NEXT, false);
                if (next.isEmpty()) {
                    return;
                }
                target = next.get();
            }
            if (row == 1) {
                var waxed = transition(target, Action.WAX, false);
                if (waxed.isEmpty()) {
                    return;
                }
                target = waxed.get();
            }
        }
        if (target == original) {
            return;
        }
        var variant = EncasingVariants.get(original.getBlock());
        boolean pipe = variant != null && variant.pipe();
        if (pipe) {
            com.simibubi.create.content.fluids.FluidTransportBehaviour.cacheFlows(player.level(), pos);
        }
        player.level().setBlockAndUpdate(pos, target);
        if (pipe) {
            com.simibubi.create.content.fluids.FluidTransportBehaviour.loadFlows(player.level(), pos);
        }
        net.minecraft.advancements.CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(player, pos, clock);
        clock.hurtAndBreak(1, player.serverLevel(), player,
                item -> player.onEquippedItemBroken(item, player.getMainHandItem() == clock
                        ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND));
        player.level().gameEvent(net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE, pos,
                net.minecraft.world.level.gameevent.GameEvent.Context.of(player, target));
    }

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
            Block currentGlass = variant == null ? state.getBlock() : variant.glass();
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                    DynamicCasings.style(currentGlass);
            Block glass = DynamicCasings.SOURCE_IDS.keySet().stream()
                    .filter(block -> DynamicCasings.source(block) == casingTarget.get())
                    .filter(block -> DynamicCasings.style(block) == style)
                    .findFirst().orElse(null);
            if (glass != null) {
                if (variant == null) {
                    return Optional.of(com.gallium0202.createcolorfulcasing.util.BlockStateProperties.copy(
                            state, glass.defaultBlockState()));
                }
                var target = EncasingVariants.all().stream().filter(v -> v.source() == variant.source()
                        && v.kind() == variant.kind() && v.glass() == glass).findFirst();
                if (target.isPresent()) {
                    return Optional.of(com.gallium0202.createcolorfulcasing.util.BlockStateProperties.copy(
                            state, target.get().block().defaultBlockState()));
                }
            }
        }
        if (includePipe && variant != null && variant.pipe()) {
            var sourceTarget = transform(variant.source(), action);
            if (sourceTarget.isPresent()) {
                return EncasingVariants.all().stream().filter(v -> v.source() == sourceTarget.get()
                        && v.kind() == variant.kind() && v.glass() == variant.glass()).findFirst()
                        .map(v -> com.gallium0202.createcolorfulcasing.util.BlockStateProperties.copy(
                                state, v.block().defaultBlockState()));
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

    public static boolean naturalEnabled() {
        if (!net.neoforged.fml.ModList.get().isLoaded("createpatina")) {
            return true;
        }
        try {
            Class<?> configClass = Class.forName("io.github.mechtasnezhevna.createpatina.PatinaConfig");
            Object config = configClass.getField("CONFIG").get(null);
            var value = (net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<?>) configClass
                    .getField("IS_RANDOM_TICK_WEATHERING_ENABLED").get(config);
            return Boolean.TRUE.equals(value.get());
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    public static void verify(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        if (net.neoforged.fml.loading.FMLEnvironment.production) {
            return;
        }
        int checked = 0;
        int failures = 0;
        // 单独验证由 Create 铜机壳生成的玻璃机壳，防止只检查包壳管道而漏掉起始阶段。
        if (net.neoforged.fml.ModList.get().isLoaded("createpatina")) {
            Block copperGlass = DynamicCasings.SOURCE_IDS.keySet().stream()
                    .filter(b -> DynamicCasings.source(b) == com.simibubi.create.AllBlocks.COPPER_CASING.get())
                    .findFirst().orElse(null);
            boolean valid = copperGlass != null;
            if (valid) {
                BlockState cursor = copperGlass.defaultBlockState();
                valid = cursor.isRandomlyTicking();
                for (int stage = 0; stage < 3; stage++) {
                    var next = transition(cursor, Action.NEXT);
                    if (next.isEmpty()) {
                        valid = false;
                        break;
                    }
                    cursor = next.get();
                }
                var waxed = transition(copperGlass.defaultBlockState(), Action.WAX);
                valid &= waxed.isPresent() && transition(waxed.get(), Action.UNWAX)
                        .map(s -> s.getBlock() == copperGlass).orElse(false);
            }
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                    "[WeatheringCompatTest] Create 铜玻璃机壳：随机刻/三阶段氧化/涂蜡还原 {}", valid ? "通过" : "失败");
        }
        for (var variant : EncasingVariants.all()) {
            if (!variant.pipe()) {
                continue;
            }
            for (Action action : Action.values()) {
                BlockState state = variant.block().defaultBlockState();
                var next = transition(state, action);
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
        com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                "[WeatheringCompatTest] 氧化/刮除/涂蜡转换目标及属性检查: {} 条，失败 {}，自然氧化开关 {}",
                checked, failures, naturalEnabled());
    }

    public static void tool(BlockEvent.BlockToolModificationEvent event) {
        Action action;
        if (event.getItemAbility().equals(ItemAbilities.AXE_WAX_OFF)) {
            action = Action.UNWAX;
        } else if (event.getItemAbility().equals(ItemAbilities.AXE_SCRAPE)) {
            action = Action.PREVIOUS;
        } else {
            return;
        }
        transition(event.getState(), action).ifPresent(event::setFinalState);
    }

    public static void wax(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK
                || !event.getItemStack().is(Items.HONEYCOMB)) {
            return;
        }
        var level = event.getLevel();
        var pos = event.getPos();
        transition(level.getBlockState(pos), Action.WAX).ifPresent(target -> {
            if (!level.isClientSide) {
                com.simibubi.create.content.fluids.FluidTransportBehaviour.cacheFlows(level, pos);
                level.setBlockAndUpdate(pos, target);
                com.simibubi.create.content.fluids.FluidTransportBehaviour.loadFlows(level, pos);
                level.levelEvent(event.getPlayer(), 3003, pos, 0);
                if (event.getPlayer() == null || !event.getPlayer().isCreative()) {
                    event.getItemStack().shrink(1);
                }
            }
            event.cancelWithResult(ItemInteractionResult.SUCCESS);
        });
    }
}
