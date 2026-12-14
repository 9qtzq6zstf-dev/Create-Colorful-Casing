package com.gallium0202.createcolorfulcasing.registry;

import com.gallium0202.createcolorfulcasing.registry.WeatheringCompat.Action;
import com.gallium0202.createcolorfulcasing.util.PipeStateUpdates;

import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** 蜂脾和斧头事件适配；转换规则由 WeatheringCompat 提供。 */
public final class WeatheringInteractions {
    private WeatheringInteractions() {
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
        WeatheringCompat.transition(event.getState(), action).ifPresent(event::setFinalState);
    }

    public static void wax(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK
                || !event.getItemStack().is(Items.HONEYCOMB)) {
            return;
        }
        var level = event.getLevel();
        var pos = event.getPos();
        WeatheringCompat.transition(level.getBlockState(pos), Action.WAX).ifPresent(target -> {
            if (!level.isClientSide) {
                PipeStateUpdates.replace(level, pos, target);
                level.levelEvent(event.getPlayer(), 3003, pos, 0);
                if (event.getPlayer() == null || !event.getPlayer().isCreative()) {
                    event.getItemStack().shrink(1);
                }
            }
            event.cancelWithResult(ItemInteractionResult.SUCCESS);
        });
    }
}
