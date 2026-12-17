package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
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
        Level level = event.getLevel();
        boolean hasWater = com.simibubi.create.content.fluids.transfer.GenericItemEmptying
                .emptyItem(level, stack, true).getFirst().getFluid().isSame(Fluids.WATER);
        DyeItem dyeItem = stack.getItem() instanceof DyeItem dye ? dye : null;
        if (dyeItem == null && !hasWater) {
            return;
        }
        BlockState state = level.getBlockState(event.getPos());
        int color = dyeItem == null ? 0 : GlowColors.dyeValue(dyeItem.getDyeColor());

        if (state.getBlock() instanceof com.simibubi.create.content.decoration.copycat.CopycatBlock
                && level.getBlockEntity(event.getPos())
                        instanceof com.simibubi.create.content.decoration.copycat.CopycatBlockEntity copycat) {
            BlockState material = copycat.getMaterial();
            if (GlowColors.isGlow(material) && material.hasProperty(GlowColors.COLOR)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (!level.isClientSide) {
                    copycat.setMaterial(GlowColors.withColor(material, color));
                }
            }
            return;
        }

        if (GlowCopycatsCompat.tryDye(level, event.getPos(), state, event.getHitVec(), color)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        if (!GlowColors.isGlow(state) || !state.hasProperty(GlowColors.COLOR)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!level.isClientSide) {
            level.setBlockAndUpdate(event.getPos(), GlowColors.withColor(state, color));
        }
    }
}
