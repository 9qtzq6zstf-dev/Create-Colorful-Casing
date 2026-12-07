package com.gallium0202.createcolorfulcasing.client;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 逐面接入 Create 的 CTModel：每个贴图组有自己的 sprite shift。 */
@OnlyIn(Dist.CLIENT)
public final class CasingCT {
    private static boolean registered;

    private CasingCT() {
    }

    public static synchronized void registerAll() {
        if (registered) {
            return;
        }
        registered = true;
        for (Block glassBlock : DynamicCasings.SOURCE_IDS.keySet()) {
            register(glassBlock);
        }
    }

    public static void register(Block glassBlock) {
        ResourceLocation sourceId = DynamicCasings.sourceId(glassBlock);
        if (sourceId == null) {
            return;
        }
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(glassBlock);
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(key, model -> {
            // 延迟到烘焙阶段：此时源方块一定已注册
            Block source = DynamicCasings.source(glassBlock);
            if (source == null) {
                return model;
            }
            CasingFaces faces = CasingFaces.resolve(source);
            Map<Direction, CTSpriteShiftEntry> byFace = new EnumMap<>(Direction.class);
            Map<String, CTSpriteShiftEntry> byLabel = new HashMap<>();
            for (Direction dir : Direction.values()) {
                String label = faces.group(dir);
                byFace.put(dir, byLabel.computeIfAbsent(label,
                        l -> CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                                CasingSprites.plain(source, l),
                                CasingSprites.connected(source, l))));
            }
            ConnectedTextureBehaviour behaviour = new ConnectedTextureBehaviour.Base() {
                @Override
                public CTSpriteShiftEntry getShift(BlockState state, Direction direction,
                                                   TextureAtlasSprite sprite) {
                    return byFace.get(direction);
                }
            };
            return new CTModel(model, behaviour);
        });
    }
}
