package com.gallium0202.createcolorfulcasing.client;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumSet;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.registry.GlassPipes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.foundation.model.BakedModelWrapperWithData;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.common.util.TriState;

/** 外壳与裸管分别渲染，让原版裸管模型保留端环、接头和内部结构。 */
final class VisiblePipeModel extends BakedModelWrapperWithData {
    private record PipeData(BlockState state, BakedModel model, ModelData data) {
    }

    private static final ModelProperty<PipeData> PIPE = new ModelProperty<>();
    private static final ModelProperty<Set<Direction>> HIDDEN_SHELL_FACES = new ModelProperty<>();

    private static boolean isOpen(BlockState state, Direction face) {
        return state.getBlock() instanceof GlassPipes.GlassEncasedWindowPipeBlock
                ? state.getValue(GlassFluidPipeBlock.AXIS) == face.getAxis()
                : state.getValue(EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(face));
    }

    VisiblePipeModel(BakedModel shell) {
        super(shell);
    }

    private static BlockState bareState(BlockState state) {
        if (state.getBlock() instanceof GlassPipes.GlassEncasedWindowPipeBlock) {
            return AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
                    .setValue(GlassFluidPipeBlock.AXIS, state.getValue(GlassFluidPipeBlock.AXIS))
                    .setValue(GlassFluidPipeBlock.ALT, state.getValue(GlassFluidPipeBlock.ALT))
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED,
                            state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED));
        }
        if (!(state.getBlock() instanceof GlassPipes.GlassEncasedPipeBlock)) {
            return state;
        }
        return EncasedPipeBlock.transferSixWayProperties(state, AllBlocks.FLUID_PIPE.getDefaultState());
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world,
                                               BlockPos pos, BlockState state, ModelData blockEntityData) {
        // 只改变渲染查询；实际世界、连接状态和方块实体不变。
        BlockAndTintGetter view = (BlockAndTintGetter) Proxy.newProxyInstance(
                BlockAndTintGetter.class.getClassLoader(), new Class<?>[]{BlockAndTintGetter.class},
                (proxy, method, args) -> {
                    try {
                        Object result = method.invoke(world, args);
                        return method.getName().equals("getBlockState") && result instanceof BlockState blockState
                                ? bareState(blockState) : result;
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
        BlockState bare = bareState(state);
        Set<Direction> hidden = EnumSet.noneOf(Direction.class);
        var casing = ((EncasedBlock) state.getBlock()).getCasing();
        GlassPipes.Variant self = GlassPipes.byBlock(state.getBlock());
        for (Direction direction : Direction.values()) {
            BlockPos neighbourPos = pos.relative(direction);
            BlockState realNeighbour = world.getBlockState(neighbourPos);
            // 对应普通玻璃机壳：隐藏这一面的外壳
            if (realNeighbour.is(casing)) {
                hidden.add(direction);
                continue;
            }
            if (!isOpen(state, direction)) {
                continue;
            }
            // 只有同种玻璃包壳管才允许隐除外壳；裸管、泵等不参与
            boolean sameEncasedPipe = self != null
                    && GlassPipes.byBlock(realNeighbour.getBlock()) == self;
            if (!sameEncasedPipe) {
                continue;
            }
            BlockState neighbour = view.getBlockState(neighbourPos);
            if (FluidPipeBlock.canConnectTo(view, neighbourPos, neighbour, direction)) {
                hidden.add(direction);
            }
        }
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(bare);
        return builder.with(HIDDEN_SHELL_FACES, Set.copyOf(hidden)).with(PIPE, new PipeData(bare, model,
                model.getModelData(view, pos, bare, blockEntityData)));
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
                                    ModelData data, RenderType renderType) {
        List<BakedQuad> quads = new ArrayList<>(super.getQuads(state, side, random, data, renderType));
        // 只过滤额外的机壳面；裸管的管身、端环和接头始终完整保留。
        Set<Direction> hidden = data.get(HIDDEN_SHELL_FACES);
        if (hidden != null) {
            quads.removeIf(quad -> hidden.contains(quad.getDirection()));
        }
        PipeData pipe = data.get(PIPE);
        if (pipe != null) {
            quads.addAll(pipe.model().getQuads(pipe.state(), side, random, pipe.data(), renderType));
        }
        return quads;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        PipeData pipe = data.get(PIPE);
        return pipe == null ? super.getRenderTypes(state, random, data)
                : ChunkRenderTypeSet.union(super.getRenderTypes(state, random, data),
                        pipe.model().getRenderTypes(pipe.state(), random, pipe.data()));
    }

    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType renderType) {
        return TriState.FALSE;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }
}
