package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** 染料右键辉光机壳：不消耗染料，只改当前方块的颜色状态。 */
public final class GlowDyeHandler {
    private GlowDyeHandler() {
    }

    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof Player player && player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof DyeItem dyeItem)) {
            return;
        }
        Level level = event.getLevel();
        BlockState state = level.getBlockState(event.getPos());
        if (!GlowColors.isGlow(state) || !state.hasProperty(GlowColors.COLOR)) {
            return;
        }
        DyeColor dye = dyeItem.getDyeColor();
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!level.isClientSide) {
            level.setBlockAndUpdate(event.getPos(), GlowColors.withColor(state, GlowColors.dyeValue(dye)));
        }
    }
}
