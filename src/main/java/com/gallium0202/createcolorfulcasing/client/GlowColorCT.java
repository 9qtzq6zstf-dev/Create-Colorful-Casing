package com.gallium0202.createcolorfulcasing.client;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.registry.CasingStyle;
import com.gallium0202.createcolorfulcasing.registry.GlowColors;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import net.createmod.catnip.data.Couple;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 颜色辉光机壳的 CT：每种颜色使用对应的染色玻璃 sprite，且不同颜色互不连接。 */
final class GlowColorCT {
    private GlowColorCT() {
    }

    static Map<CasingStyle, CTSpriteShiftEntry> casingShifts(Block source, String label) {
        Map<CasingStyle, CTSpriteShiftEntry> shifts = new EnumMap<>(CasingStyle.class);
        for (int color = 0; color <= 16; color++) {
            CasingStyle style = GlowColors.style(color);
            net.minecraft.resources.ResourceLocation target = color == 0
                    ? CasingSprites.connected(source, label, style)
                    : CasingSprites.glowColor(source, label, color, true);
            shifts.computeIfAbsent(style, s -> CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                    CasingSprites.plain(source, label, CasingStyle.GLOW), target));
        }
        return shifts;
    }

    static Map<CasingStyle, Map<Direction, CTSpriteShiftEntry>> faceShifts(Block source, CasingFaces faces) {
        Map<CasingStyle, Map<Direction, CTSpriteShiftEntry>> result = new EnumMap<>(CasingStyle.class);
        for (int color = 0; color <= 16; color++) {
            CasingStyle style = GlowColors.style(color);
            if (result.containsKey(style)) {
                continue;
            }
            Map<String, CTSpriteShiftEntry> byLabel = new HashMap<>();
            Map<Direction, CTSpriteShiftEntry> byFace = new EnumMap<>(Direction.class);
            for (Direction dir : Direction.values()) {
                String label = faces.group(dir);
                net.minecraft.resources.ResourceLocation target = color == 0
                        ? CasingSprites.connected(source, label, style)
                        : CasingSprites.glowColor(source, label, color, true);
                byFace.put(dir, byLabel.computeIfAbsent(label, l -> CTSpriteShifter.getCT(
                        AllCTTypes.OMNIDIRECTIONAL,
                        CasingSprites.plain(source, l, CasingStyle.GLOW), target)));
            }
            result.put(style, byFace);
        }
        return result;
    }

    static final class Casing extends EncasedCTBehaviour {
        private final Map<CasingStyle, Map<Direction, CTSpriteShiftEntry>> shifts;

        Casing(Map<CasingStyle, Map<Direction, CTSpriteShiftEntry>> shifts) {
            super(shifts.get(CasingStyle.GLOW).get(Direction.UP));
            this.shifts = shifts;
        }

        @Override
        public CTSpriteShiftEntry getShift(BlockState state, Direction direction, TextureAtlasSprite sprite) {
            return shifts.get(GlowColors.style(state)).get(direction);
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader,
                                  BlockPos pos, BlockPos otherPos, Direction face) {
            return GlowColors.sameColor(state, other)
                    && super.connectsTo(state, other, reader, pos, otherPos, face);
        }
    }

    static final class Encased extends EncasedCTBehaviour {
        private final Map<CasingStyle, CTSpriteShiftEntry> shifts;

        Encased(Map<CasingStyle, CTSpriteShiftEntry> shifts) {
            super(shifts.get(CasingStyle.GLOW));
            this.shifts = shifts;
        }

        @Override
        public CTSpriteShiftEntry getShift(BlockState state, Direction direction, TextureAtlasSprite sprite) {
            return shifts.get(GlowColors.style(state));
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader,
                                  BlockPos pos, BlockPos otherPos, Direction face) {
            return GlowColors.sameColor(state, other)
                    && super.connectsTo(state, other, reader, pos, otherPos, face);
        }
    }

    static final class Cog extends EncasedCogCTBehaviour {
        private final Map<CasingStyle, CTSpriteShiftEntry> casingShifts;
        private final Couple<CTSpriteShiftEntry> sideShifts;
        private final boolean large;

        Cog(Map<CasingStyle, CTSpriteShiftEntry> casingShifts,
            Couple<CTSpriteShiftEntry> sideShifts, boolean large) {
            super(casingShifts.get(CasingStyle.GLOW), large ? null : sideShifts);
            this.casingShifts = casingShifts;
            this.sideShifts = sideShifts;
            this.large = large;
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader,
                                  BlockPos pos, BlockPos otherPos, Direction face) {
            return GlowColors.sameColor(state, other)
                    && super.connectsTo(state, other, reader, pos, otherPos, face);
        }

        @Override
        public CTSpriteShiftEntry getShift(BlockState state, Direction direction, TextureAtlasSprite sprite) {
            Direction.Axis axis = state.getValue(EncasedCogwheelBlock.AXIS);
            if (large || axis == direction.getAxis()) {
                if (axis == direction.getAxis() && state.getValue(
                        direction.getAxisDirection() == Direction.AxisDirection.POSITIVE
                                ? EncasedCogwheelBlock.TOP_SHAFT
                                : EncasedCogwheelBlock.BOTTOM_SHAFT)) {
                    return null;
                }
                return casingShifts.get(GlowColors.style(state));
            }
            return sideShifts.get(axis == Direction.Axis.X
                    || axis == Direction.Axis.Z && direction.getAxis() == Direction.Axis.X);
        }
    }
}
