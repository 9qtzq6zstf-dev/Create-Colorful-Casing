package com.gallium0202.createcolorfulcasing.client;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumSet;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.registry.GlassPipes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.fluids.FluidTransportBehaviour.AttachmentTypes;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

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
final class VisiblePipeModel extends BakedModelWrapper<BakedModel> {
    private record PipeData(BlockState state, BakedModel model, ModelData data,
                            List<BakedModel> boundaryRims) {
    }

    private static final ModelProperty<PipeData> PIPE = new ModelProperty<>();
    private static final Set<net.minecraft.world.level.block.Block> CHECKED_MODELS =
            java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final ModelProperty<Set<Direction>> HIDDEN_SHELL_FACES = new ModelProperty<>();

    VisiblePipeModel(BakedModel shell) {
        super(shell);
    }

    private static BlockState bareState(BlockState state) {
        var variant = com.gallium0202.createcolorfulcasing.registry.EncasingVariants.get(state.getBlock());
        if (variant != null && (variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.PIPE
                || variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.GLASS_PIPE)) {
            if (variant.source() instanceof GlassFluidPipeBlock) {
                return com.gallium0202.createcolorfulcasing.util.BlockStateProperties.copy(
                        state, variant.source().defaultBlockState());
            }
            return EncasedPipeBlock.transferSixWayProperties(state, variant.source().defaultBlockState());
        }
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
    public ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData data) {
        ModelData shell = originalModel.getModelData(world, pos, state, data);
        return gatherModelData(shell.derive(), world, pos, state, data).build();
    }

    private ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world,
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
        // 外壳状态可能来自玻璃代理；内部模型必须使用世界中真实附属管道的来源。
        BlockState actual = world.getBlockState(pos);
        BlockState bare = bareState(state);
        Set<Direction> hidden = EnumSet.noneOf(Direction.class);
        List<BakedModel> boundaryRims = new ArrayList<>();
        var casing = ((EncasedBlock) state.getBlock()).getCasing();
        for (Direction direction : Direction.values()) {
            BlockPos neighbourPos = pos.relative(direction);
            BlockState realNeighbour = world.getBlockState(neighbourPos);
            // 对应普通玻璃机壳：隐藏这一面的外壳
            if (realNeighbour.is(casing)) {
                hidden.add(direction);
                continue;
            }
            // 外壳是否相接与内部管道是否连通无关。原版、附属、普通及玻璃管统一判断。
            var neighbourVariant = com.gallium0202.createcolorfulcasing.registry.EncasingVariants
                    .get(realNeighbour.getBlock());
            // Create 会省略同轴玻璃管之间的端环，但这里有有壳/无壳边界。
            // 仅从包壳侧补一套 Create 标准端环，不改变邻居、流动或外壳接触面。
            if (bare.getBlock() instanceof GlassFluidPipeBlock
                    && realNeighbour.getBlock() instanceof GlassFluidPipeBlock
                    && neighbourVariant == null
                    && bare.getValue(GlassFluidPipeBlock.AXIS) == direction.getAxis()
                    && realNeighbour.getValue(GlassFluidPipeBlock.AXIS) == direction.getAxis()) {
                for (var partial : AttachmentTypes.RIM.partials) {
                    boundaryRims.add(AllPartialModels.PIPE_ATTACHMENTS.get(partial).get(direction).get());
                }
            }
            if (neighbourVariant != null && neighbourVariant.pipe() && neighbourVariant.glass() == casing) {
                hidden.add(direction);
            }
        }
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(bare);
        ModelData pipeData = model.getModelData(view, pos, bare, blockEntityData);
        if (!net.neoforged.fml.loading.FMLEnvironment.production && CHECKED_MODELS.add(actual.getBlock())) {
            int count = model.getQuads(bare, null, RandomSource.create(42), pipeData, null).size();
            for (Direction face : Direction.values()) {
                count += model.getQuads(bare, face, RandomSource.create(42), pipeData, null).size();
            }
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                    "[VisiblePipeCheck] 实际方块={} 裸管={} 模型={} 面片数={}", actual.getBlock(),
                    bare.getBlock(), model.getClass().getName(), count);
        }
        return builder.with(HIDDEN_SHELL_FACES, Set.copyOf(hidden)).with(PIPE, new PipeData(bare, model,
                pipeData, List.copyOf(boundaryRims)));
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
            for (BakedModel rim : pipe.boundaryRims()) {
                if (renderType == null || rim.getRenderTypes(pipe.state(), random, pipe.data()).contains(renderType)) {
                    quads.addAll(rim.getQuads(pipe.state(), side, random, pipe.data(), renderType));
                }
            }
        }
        if (GlowShade.isGlow(state)) {
            quads.replaceAll(GlowShade::withoutShade);
        }
        return quads;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        PipeData pipe = data.get(PIPE);
        if (pipe == null) {
            return super.getRenderTypes(state, random, data);
        }
        List<ChunkRenderTypeSet> types = new ArrayList<>();
        types.add(super.getRenderTypes(state, random, data));
        types.add(pipe.model().getRenderTypes(pipe.state(), random, pipe.data()));
        for (BakedModel rim : pipe.boundaryRims()) {
            types.add(rim.getRenderTypes(pipe.state(), random, pipe.data()));
        }
        return ChunkRenderTypeSet.union(types);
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
