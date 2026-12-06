package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.registry.ModBlocks;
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
 *
 * <p>合成贴图本身已经是 8x8 个 16x16 瓦片的 CT 表（与 Create 机壳一致），
 * 这里只负责把「原始贴图 -> 连接贴图」的映射注册进 Create 的模型替换器。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class CasingCT {
    private CasingCT() {
    }

    public static void registerAll() {
        // 第一步的静态测试方块；后续动态注册的玻璃机壳也走这里
        register(ModBlocks.ANDESITE_GLASS_CASING.get());
    }

    public static void register(Block glassBlock) {
        Block source = ModBlocks.sourceCasing(glassBlock);
        if (source == null) {
            return;
        }
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(glassBlock);
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(key, model -> {
            // 延迟到烘焙阶段再解析 sprite，此时图集已经拼好
            CTSpriteShiftEntry shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                    CasingSprites.plain(source), CasingSprites.connected(source));
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                    "[CasingCT] 烘焙: {} -> {} + {}", key,
                    shift.getOriginalResourceLocation(), shift.getTargetResourceLocation());
            return new CTModel(model, new SimpleCTBehaviour(shift));
        });
    }
}
