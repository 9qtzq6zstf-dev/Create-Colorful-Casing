package com.gallium0202.createcolorfulcasing.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.fluids.FluidTransportBehaviour.AttachmentTypes;
import com.simibubi.create.content.fluids.FluidTransportBehaviour.AttachmentTypes.ComponentPartials;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.foundation.model.BakedModelWrapperWithData;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** 给玻璃包壳管道补回 Create 的管道端环/接头模型。 */
@OnlyIn(Dist.CLIENT)
public class GlassPipeAttachmentModel extends BakedModelWrapperWithData {
    private static final ModelProperty<Map<Direction, AttachmentTypes>> ATTACHMENTS =
            new ModelProperty<>();

    public GlassPipeAttachmentModel(BakedModel template) {
        super(template);
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world,
                                                BlockPos pos, BlockState state,
                                                ModelData blockEntityData) {
        Map<Direction, AttachmentTypes> map = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values()) {
            BooleanProperty property = EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(direction);
            if (property == null || !state.hasProperty(property) || !state.getValue(property)) {
                continue;
            }
            BlockState neighbour = world.getBlockState(pos.relative(direction));
            boolean pipe = neighbour.getBlock() instanceof FluidPipeBlock
                    || neighbour.getBlock() instanceof EncasedPipeBlock
                    || neighbour.getBlock() instanceof GlassFluidPipeBlock;
            map.put(direction, pipe ? AttachmentTypes.CONNECTION : AttachmentTypes.RIM);
        }
        return builder.with(ATTACHMENTS, map);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand,
                                    ModelData data, RenderType renderType) {
        List<BakedQuad> quads = new ArrayList<>(super.getQuads(state, side, rand, data, renderType));
        Map<Direction, AttachmentTypes> map = data.get(ATTACHMENTS);
        if (map == null) {
            return quads;
        }
        for (Map.Entry<Direction, AttachmentTypes> entry : map.entrySet()) {
            Direction direction = entry.getKey();
            for (ComponentPartials partial : entry.getValue().partials) {
                quads.addAll(AllPartialModels.PIPE_ATTACHMENTS.get(partial)
                        .get(direction).get()
                        .getQuads(state, side, rand, data, renderType));
            }
        }
        return quads;
    }
}
