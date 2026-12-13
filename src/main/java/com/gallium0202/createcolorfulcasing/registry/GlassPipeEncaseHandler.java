package com.gallium0202.createcolorfulcasing.registry;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.decoration.encasing.EncasableBlock;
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
        if (DynamicCasings.isActive(casing) && AddonPipeVariants.tryEncase(event, casing)) {
            return;
        }
        GlassPipes.Variant variant = GlassPipes.byGlass(casing);
        if (variant == null || !DynamicCasings.isActive(casing)) {
            return;
        }

        Level level = event.getLevel();
        BlockState target = level.getBlockState(event.getPos());

        // 普通管道由 Create 的 tryEncase / EncasingRegistry 处理，与铜机壳一致。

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
                ((EncasableBlock) AllBlocks.FLUID_PIPE.get()).playEncaseSound(level, event.getPos());
            }
            event.cancelWithResult(ItemInteractionResult.SUCCESS);
        }
    }
}
