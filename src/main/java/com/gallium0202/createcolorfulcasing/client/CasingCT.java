package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 连接纹理接入：完全复用 Create 的 CTModel + AllCTTypes.OMNIDIRECTIONAL。
 */
@OnlyIn(Dist.CLIENT)
public final class CasingCT {
    private CasingCT() {
    }

    public static void registerAll() {
        for (Block glassBlock : DynamicCasings.SOURCE_CASINGS.keySet()) {
            register(glassBlock);
        }
    }

    public static void register(Block glassBlock) {
        Block source = DynamicCasings.SOURCE_CASINGS.get(glassBlock);
        if (source == null) {
            return;
        }
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(glassBlock);
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(key, model -> {
            // 延迟到烘焙阶段再解析 sprite，此时图集已经拼好
            CTSpriteShiftEntry shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                    CasingSprites.plain(source), CasingSprites.connected(source));
            return new CTModel(model, new SimpleCTBehaviour(shift));
        });
    }
}
