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

    private static final java.util.Set<String> LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();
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
            // 相邻是包壳管才用接头；普通玻璃机壳/空气都保留端环
            map.put(direction, type == Neighbour.PIPE
                    ? AttachmentTypes.CONNECTION : AttachmentTypes.RIM);
        }
        if (!LOGGED.contains(pos.toShortString())) {
            LOGGED.add(pos.toShortString());
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                    "[PipeCull] gather {} at {} -> {}", state.getBlock(), pos, neighbours);
        }
        builder.with(ATTACHMENTS, map);
        return builder.with(NEIGHBOURS, neighbours);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand,
                                    ModelData data, RenderType renderType) {
        List<BakedQuad> quads = new ArrayList<>(super.getQuads(state, side, rand, data, renderType));
        if (LOGGED.add("q:" + state.getBlock() + ":" + side)) {
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                    "[PipeQuads] {} side={} n={}", state.getBlock(), side, quads.size());
        }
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
        if (neighbours != null) {
            quads.removeIf(quad -> shouldRemove(state, quad, side, neighbours));
            if (LOGGED.add("f:" + state.getBlock() + ":" + side)) {
                com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                        "[PipeFilter] {} side={} after={}", state.getBlock(), side, quads.size());
            }
        }
        return quads;
    }

    private boolean shouldRemove(BlockState state, BakedQuad quad, Direction querySide,
                                  Map<Direction, Neighbour> neighbours) {
        Direction face = querySide != null ? querySide : quad.getDirection();
        if (face == null) {
            return false;
        }
        Neighbour neighbour = neighbours.get(face);
        if (neighbour == null) {
            return false;
        }
        boolean open;
        if (window) {
            open = state.hasProperty(GlassFluidPipeBlock.AXIS)
                    && state.getValue(GlassFluidPipeBlock.AXIS) == face.getAxis();
        } else {
            BooleanProperty property = EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(face);
            open = property != null && state.hasProperty(property) && state.getValue(property);
        }
        String sprite = quad.getSprite().contents().name().getPath();
        boolean opening = sprite.contains("encased_pipe");
        boolean flat = flatSprite != null && sprite.equals(flatSprite);
        if (open) {
            if (neighbour == Neighbour.OTHER) {
                // 外露端：只剔除端环上与外层开口同向、且共面重叠的那一面。
                // 同侧反向面、端环侧面、管道本体都保留。
                // 旋转后的模型法线符号可能反；只比较轴，边界判断负责区分外露面
                return !opening && normalOf(quad).getAxis() == face.getAxis()
                        && isOnBoundary(quad, face);
            }
            return opening;
        }
        return flat && (neighbour == Neighbour.CASING || neighbour == Neighbour.PIPE);
    }

    private static boolean isOnBoundary(BakedQuad quad, Direction face) {
        int[] vertices = quad.getVertices();
        int axis = face.getAxis().ordinal();
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            float value = Float.intBitsToFloat(vertices[i * 8 + axis]);
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        // 端面/端环外圈一般贴在 16 或 0；留 0.5px 容差，避免与外壳开口共面闪烁
        return max - min < 0.5f && (min < 0.5f || min > 15.5f);
    }

    private static Direction normalOf(BakedQuad quad) {
        int[] vertices = quad.getVertices();
        float x0 = Float.intBitsToFloat(vertices[0]);
        float y0 = Float.intBitsToFloat(vertices[1]);
        float z0 = Float.intBitsToFloat(vertices[2]);
        float x1 = Float.intBitsToFloat(vertices[8]);
        float y1 = Float.intBitsToFloat(vertices[9]);
        float z1 = Float.intBitsToFloat(vertices[10]);
        float x2 = Float.intBitsToFloat(vertices[16]);
        float y2 = Float.intBitsToFloat(vertices[17]);
        float z2 = Float.intBitsToFloat(vertices[18]);
        float ax = x1 - x0, ay = y1 - y0, az = z1 - z0;
        float bx = x2 - x0, by = y2 - y0, bz = z2 - z0;
        float nx = ay * bz - az * by;
        float ny = az * bx - ax * bz;
        float nz = ax * by - ay * bx;
        float axAbs = Math.abs(nx), ayAbs = Math.abs(ny), azAbs = Math.abs(nz);
        if (axAbs >= ayAbs && axAbs >= azAbs) {
            return nx >= 0 ? Direction.EAST : Direction.WEST;
        }
        if (ayAbs >= azAbs) {
            return ny >= 0 ? Direction.UP : Direction.DOWN;
        }
        return nz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
