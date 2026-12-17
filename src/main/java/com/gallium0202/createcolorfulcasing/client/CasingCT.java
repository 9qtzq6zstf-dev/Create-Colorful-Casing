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

    /** 把玻璃机壳本身登记为 casing，才能和套壳方块互相连接。 */
    public static void makeGlassCasingsConnect() {
        var connectivity = CreateClient.CASING_CONNECTIVITY;
        if (connectivity == null) {
            return;
        }
        for (Block glassBlock : DynamicCasings.SOURCE_IDS.keySet()) {
            Block source = DynamicCasings.source(glassBlock);
            if (source == null) {
                continue;
            }
            CasingFaces faces = CasingFaces.resolve(source);
            String label = faces.group(Direction.UP);
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                    DynamicCasings.style(glassBlock);
            CTSpriteShiftEntry shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                    CasingSprites.plain(source, label, style),
                    CasingSprites.connected(source, label, style));
            connectivity.makeCasing(glassBlock, shift);
        }
    }

    /** 给套壳变体挂 Create 原版 CT 行为（casing + 侧面）。 */
    public static void registerEncasedAll() {
        for (var variant : com.gallium0202.createcolorfulcasing.registry.EncasedVariants.all()) {
            if (com.gallium0202.createcolorfulcasing.registry.AddonKineticVariants.get(variant.block()) != null) {
                continue;
            }
            Block source = DynamicCasings.source(variant.glass());
            if (source == null) {
                continue;
            }
            CasingFaces faces = CasingFaces.resolve(source);
            String label = faces.group(Direction.UP);
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                    DynamicCasings.style(variant.glass());
            CTSpriteShiftEntry casingShift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                    CasingSprites.plain(source, label, style),
                    CasingSprites.connected(source, label, style));
            CTSpriteShiftEntry sideV = CTSpriteShifter.getCT(AllCTTypes.VERTICAL,
                    CasingSprites.encasedSide(source), CasingSprites.encasedSideConnected(source));
            CTSpriteShiftEntry sideH = CTSpriteShifter.getCT(AllCTTypes.HORIZONTAL,
                    CasingSprites.encasedSide(source), CasingSprites.encasedSideConnected(source));
            ConnectedTextureBehaviour behaviour = switch (variant.kind()) {
                case SHAFT -> new com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour(
                        casingShift);
                case COGWHEEL -> new com.simibubi.create.content.kinetics.simpleRelays.encased
                        .EncasedCogCTBehaviour(casingShift,
                                net.createmod.catnip.data.Couple.create(sideV, sideH));
                case LARGE_COGWHEEL -> new com.simibubi.create.content.kinetics.simpleRelays.encased
                        .EncasedCogCTBehaviour(casingShift);
            };
            var connectivity = CreateClient.CASING_CONNECTIVITY;
            if (connectivity != null) {
                connectivity.make(variant.block(), casingShift, (state, face) -> switch (variant.kind()) {
                    case SHAFT -> face.getAxis() != state.getValue(
                            com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS);
                    case COGWHEEL, LARGE_COGWHEEL -> face.getAxis() == state.getValue(
                            com.simibubi.create.content.kinetics.simpleRelays.encased
                                    .EncasedCogwheelBlock.AXIS)
                            && !state.getValue(face.getAxisDirection()
                                    == net.minecraft.core.Direction.AxisDirection.POSITIVE
                                            ? com.simibubi.create.content.kinetics.simpleRelays
                                                    .encased.EncasedCogwheelBlock.TOP_SHAFT
                                            : com.simibubi.create.content.kinetics.simpleRelays
                                                    .encased.EncasedCogwheelBlock.BOTTOM_SHAFT);
                });
            }
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(variant.block());
            CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(key,
                    model -> new GlassCTModel(model, behaviour));
        }
    }

    public static void register(Block glassBlock) {
        ResourceLocation sourceId = DynamicCasings.sourceId(glassBlock);
        if (sourceId == null) {
            return;
        }
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(glassBlock);
        com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                DynamicCasings.style(glassBlock);
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(key, model -> {
            // 延迟到烘焙阶段：此时源方块一定已注册
            Block source = DynamicCasings.source(glassBlock);
            if (source == null) {
                return model;
            }
            CasingFaces faces = CasingFaces.resolve(source);
            if (style.glow()) {
                return new GlassCTModel(model, new GlowColorCT.Casing(GlowColorCT.faceShifts(source, faces)));
            }
            Map<Direction, CTSpriteShiftEntry> byFace = new EnumMap<>(Direction.class);
            Map<String, CTSpriteShiftEntry> byLabel = new HashMap<>();
            for (Direction dir : Direction.values()) {
                String label = faces.group(dir);
                byFace.put(dir, byLabel.computeIfAbsent(label,
                        l -> CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                                CasingSprites.plain(source, l, style),
                                CasingSprites.connected(source, l, style))));
            }
            // 复用 Create 的 EncasedCTBehaviour：连接判断走 CasingConnectivity，
            // 而不是 Base 默认的“只连相同方块”
            ConnectedTextureBehaviour behaviour = new com.simibubi.create.content.decoration.encasing
                    .EncasedCTBehaviour(byFace.get(Direction.UP)) {
                @Override
                public CTSpriteShiftEntry getShift(BlockState state, Direction direction,
                                                   TextureAtlasSprite sprite) {
                    return byFace.get(direction);
                }
            };
            return new GlassCTModel(model, behaviour);
        });
    }
}
