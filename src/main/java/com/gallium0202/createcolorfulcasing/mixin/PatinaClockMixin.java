package com.gallium0202.createcolorfulcasing.mixin;

import com.gallium0202.createcolorfulcasing.compat.patina.PatinaClockCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 可选 Patina 桥接：网络权限和距离检查仍由其原生 payload 执行。 */
@Pseudo
@Mixin(targets = "io.github.mechtasnezhevna.createpatina.item.PatinaClockItem", remap = false)
public abstract class PatinaClockMixin {
    @Inject(method = {"canInteractWith", "canAdjustState"}, at = @At("HEAD"), cancellable = true)
    private static void acceptsGlass(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (PatinaClockCompat.clockSource(state) != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "applyShortAction", at = @At("HEAD"), cancellable = true)
    private static void shortAction(ServerPlayer player, BlockPos pos, ItemStack clock, CallbackInfo ci) {
        if (PatinaClockCompat.clockSource(player.level().getBlockState(pos)) != null) {
            PatinaClockCompat.applyClock(player, pos, clock, -1, 0);
            ci.cancel();
        }
    }

    @Inject(method = "applySelectedState", at = @At("HEAD"), cancellable = true)
    private static void selectedAction(ServerPlayer player, BlockPos pos, ItemStack clock,
            int row, int value, CallbackInfo ci) {
        if (PatinaClockCompat.clockSource(player.level().getBlockState(pos)) != null) {
            PatinaClockCompat.applyClock(player, pos, clock, row, value);
            ci.cancel();
        }
    }
}
