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
import com.gallium0202.createcolorfulcasing.registry.GlassCasingBlock;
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
    private static final ModelProperty<Map<Direction, Neighbour>> NEIGHBOURS =
            new ModelProperty<>();

    private enum Neighbour {
        PIPE, CASING, OTHER
    }

    private final boolean window;
    private final String flatSprite;

    public GlassPipeAttachmentModel(BakedModel template, boolean window, String flatSprite) {
        super(template);
        this.window = window;
        this.flatSprite = flatSprite;
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world,
                                                BlockPos pos, BlockState state,
                                                ModelData blockEntityData) {
        Map<Direction, AttachmentTypes> map = new EnumMap<>(Direction.class);
        Map<Direction, Neighbour> neighbours = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values()) {
            boolean open;
            if (window) {
                open = state.hasProperty(GlassFluidPipeBlock.AXIS)
                        && state.getValue(GlassFluidPipeBlock.AXIS) == direction.getAxis();
            } else {
                BooleanProperty property = EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(direction);
                open = property != null && state.hasProperty(property) && state.getValue(property);
            }
            BlockState neighbour = world.getBlockState(pos.relative(direction));
            Neighbour type = neighbour.getBlock() instanceof FluidPipeBlock
                    || neighbour.getBlock() instanceof EncasedPipeBlock
                    || neighbour.getBlock() instanceof GlassFluidPipeBlock
                    ? Neighbour.PIPE
                    : neighbour.getBlock() instanceof GlassCasingBlock
                    ? Neighbour.CASING
                    : Neighbour.OTHER;
            neighbours.put(direction, type);
            if (!open) {
                continue;
            }
            map.put(direction, type == Neighbour.OTHER
                    ? AttachmentTypes.RIM : AttachmentTypes.CONNECTION);
        }
        builder.with(ATTACHMENTS, map);
        return builder.with(NEIGHBOURS, neighbours);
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

        Map<Direction, Neighbour> neighbours = data.get(NEIGHBOURS);
        if (neighbours != null && side != null) {
            Neighbour neighbour = neighbours.get(side);
            if (neighbour != null) {
                boolean open;
                if (window) {
                    open = state.hasProperty(GlassFluidPipeBlock.AXIS)
                            && state.getValue(GlassFluidPipeBlock.AXIS) == side.getAxis();
                } else {
                    BooleanProperty property = EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(side);
                    open = property != null && state.hasProperty(property)
                            && state.getValue(property);
                }
                quads.removeIf(quad -> {
                    String sprite = quad.getSprite().contents().name().getPath();
                    boolean opening = sprite.contains("encased_pipe");
                    boolean flat = flatSprite != null && sprite.equals(flatSprite);
                    if (open) {
                        // 外露端：保留外壳开口，剔除管道端面
                        // 相邻管道/机壳：保留管道，剔除外壳开口
                        if (neighbour == Neighbour.OTHER) {
                            return !opening;
                        }
                        return opening;
                    }
                    // 侧面贴普通玻璃机壳：剔除外壳平面，保留管道
                    return flat && (neighbour == Neighbour.CASING || neighbour == Neighbour.PIPE);
                });
            }
        }
        return quads;
    }
}
