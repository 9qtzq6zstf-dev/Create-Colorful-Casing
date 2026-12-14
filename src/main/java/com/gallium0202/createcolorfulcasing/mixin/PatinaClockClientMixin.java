package com.gallium0202.createcolorfulcasing.mixin;

import com.gallium0202.createcolorfulcasing.compat.patina.PatinaClockCompat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 选择界面读取来源铜部件的阶段，世界中的玻璃方块不变。 */
@Pseudo
@Mixin(targets = "io.github.mechtasnezhevna.createpatina.client.PatinaClockClientHandler", remap = false)
public abstract class PatinaClockClientMixin {
    @Redirect(method = "onClientTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;"))
    private static Block glassSource(BlockState state) {
        Block source = PatinaClockCompat.clockSource(state);
        return source == null ? state.getBlock() : source;
    }
}
