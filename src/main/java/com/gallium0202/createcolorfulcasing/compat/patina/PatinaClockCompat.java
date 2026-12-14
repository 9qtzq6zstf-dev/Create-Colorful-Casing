package com.gallium0202.createcolorfulcasing.compat.patina;

import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.gallium0202.createcolorfulcasing.registry.EncasingVariants;
import com.gallium0202.createcolorfulcasing.registry.WeatheringCompat;
import com.gallium0202.createcolorfulcasing.registry.WeatheringCompat.Action;
import com.gallium0202.createcolorfulcasing.util.PipeStateUpdates;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Patina 1.1.2 时钟桥接；Mixin 仅委托，原生 payload 仍负责权限与距离检查。 */
public final class PatinaClockCompat {
    private PatinaClockCompat() {
    }

    /** 界面读取外层来源机壳；没有来源转换关系时不接管原生行为。 */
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
            return java.util.Arrays.stream(Action.values())
                    .anyMatch(a -> WeatheringCompat.transform(source, a).isPresent()) ? source : null;
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    public static void applyClock(ServerPlayer player, BlockPos pos, ItemStack clock, int row, int value) {
        BlockState original = player.level().getBlockState(pos);
        BlockState target = original;
        if (row == -1) {
            target = WeatheringCompat.transitionCasing(original, Action.NEXT).orElse(original);
        } else {
            if (row < 0 || row > 1 || value < 0 || value > 3) {
                return;
            }
            target = WeatheringCompat.transitionCasing(target, Action.UNWAX).orElse(target);
            for (int i = 0; i < 3; i++) {
                target = WeatheringCompat.transitionCasing(target, Action.PREVIOUS).orElse(target);
            }
            for (int i = 0; i < value; i++) {
                var next = WeatheringCompat.transitionCasing(target, Action.NEXT);
                if (next.isEmpty()) {
                    return;
                }
                target = next.get();
            }
            if (row == 1) {
                var waxed = WeatheringCompat.transitionCasing(target, Action.WAX);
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
        if (variant != null && variant.pipe()) {
            PipeStateUpdates.replace(player.level(), pos, target);
        } else {
            player.level().setBlockAndUpdate(pos, target);
        }
        net.minecraft.advancements.CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(player, pos, clock);
        clock.hurtAndBreak(1, player.serverLevel(), player,
                item -> player.onEquippedItemBroken(item, player.getMainHandItem() == clock
                        ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND));
        player.level().gameEvent(net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE, pos,
                net.minecraft.world.level.gameevent.GameEvent.Context.of(player, target));
    }
}
