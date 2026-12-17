package com.gallium0202.createcolorfulcasing.client;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** 两侧均按实际玻璃外观判断连接，世界中的附属方块保持原样。 */
final class GlassCTModel extends CTModel {
    private static final ModelProperty<Set<Direction>> MESH_CULL = new ModelProperty<>();

    GlassCTModel(BakedModel model, ConnectedTextureBehaviour behaviour) {
        super(model, behaviour);
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world,
            BlockPos pos, BlockState state, ModelData data) {
        ModelData.Builder result = super.gatherModelData(builder, world, pos, state, data);
        Set<Direction> cull = EnumSet.noneOf(Direction.class);
        if (state.getBlock() instanceof EncasedCogwheelBlock
                && state.hasProperty(EncasedCogwheelBlock.AXIS)) {
            Direction.Axis axis = state.getValue(EncasedCogwheelBlock.AXIS);
            for (Direction direction : Direction.values()) {
                BlockState adjacent = world.getBlockState(pos.relative(direction));
                if (adjacent.getBlock() == state.getBlock()
                        && adjacent.hasProperty(EncasedCogwheelBlock.AXIS)
                        && adjacent.getValue(EncasedCogwheelBlock.AXIS) == axis
                        && direction.getAxis() != axis) {
                    cull.add(direction);
                }
            }
        }
        return result.with(MESH_CULL, cull);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand,
                                    ModelData data, RenderType renderType) {
        List<BakedQuad> quads = super.getQuads(state, side, rand, data, renderType);
        Set<Direction> cull = data.get(MESH_CULL);
        if (cull == null || cull.isEmpty()) {
            return GlowShade.isGlow(state)
                    ? quads.stream().map(GlowShade::withoutShade).toList()
                    : quads;
        }
        if (side != null) {
            quads = cull.contains(side) ? List.of() : quads;
        } else {
            quads = quads.stream()
                    .filter(quad -> quad.getDirection() == null || !cull.contains(quad.getDirection()))
                    .toList();
        }
        if (GlowShade.isGlow(state)) {
            quads = quads.stream().map(GlowShade::withoutShade).toList();
        }
        return quads;
    }
}
