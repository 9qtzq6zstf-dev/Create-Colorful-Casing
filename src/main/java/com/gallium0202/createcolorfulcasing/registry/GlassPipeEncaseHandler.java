package com.gallium0202.createcolorfulcasing.registry;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;

import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

/** 让玻璃机壳也能给管道包壳：普通管 → 六向；开窗直管 → 直管。 */
public final class GlassPipeEncaseHandler {
    private GlassPipeEncaseHandler() {
    }

    public static void onUseItemOn(UseItemOnBlockEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof GlassCasingItem casingItem)) {
            return;
        }
        Block casing = casingItem.getBlock();
        GlassPipes.Variant variant = GlassPipes.byGlass(casing);
        if (variant == null) {
            return;
        }

        Level level = event.getLevel();
        BlockState target = level.getBlockState(event.getPos());

        if (target.getBlock() == AllBlocks.FLUID_PIPE.get()) {
            if (!level.isClientSide) {
                FluidTransportBehaviour.cacheFlows(level, event.getPos());
                BlockState newState = EncasedPipeBlock.transferSixWayProperties(
                        target, variant.normal().defaultBlockState());
                if (target.hasProperty(BlockStateProperties.WATERLOGGED)
                        && newState.hasProperty(BlockStateProperties.WATERLOGGED)) {
                    newState = newState.setValue(BlockStateProperties.WATERLOGGED,
                            target.getValue(BlockStateProperties.WATERLOGGED));
                }
                level.setBlockAndUpdate(event.getPos(), newState);
                FluidTransportBehaviour.loadFlows(level, event.getPos());
                if (event.getPlayer() != null && !event.getPlayer().isCreative()) {
                    stack.shrink(1);
                }
            }
            event.cancelWithResult(ItemInteractionResult.SUCCESS);
            return;
        }

        if (target.getBlock() == AllBlocks.GLASS_FLUID_PIPE.get()) {
            if (!level.isClientSide) {
                FluidTransportBehaviour.cacheFlows(level, event.getPos());
                BlockState newState = variant.window().defaultBlockState()
                        .setValue(GlassFluidPipeBlock.AXIS,
                                target.getValue(GlassFluidPipeBlock.AXIS))
                        .setValue(GlassFluidPipeBlock.ALT,
                                target.getValue(GlassFluidPipeBlock.ALT))
                        .setValue(BlockStateProperties.WATERLOGGED,
                                target.getValue(BlockStateProperties.WATERLOGGED));
                level.setBlockAndUpdate(event.getPos(), newState);
                FluidTransportBehaviour.loadFlows(level, event.getPos());
                if (event.getPlayer() != null && !event.getPlayer().isCreative()) {
                    stack.shrink(1);
                }
            }
            event.cancelWithResult(ItemInteractionResult.SUCCESS);
        }
    }
}
