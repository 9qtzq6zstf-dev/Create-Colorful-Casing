package com.gallium0202.createcolorfulcasing.registry;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.EncasableBlock;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.gallium0202.createcolorfulcasing.util.BlockStateProperties;
import com.gallium0202.createcolorfulcasing.util.PipeStateUpdates;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.RegisterEvent;

/** 在方块注册结束、物品注册期间读取套壳关系，生成独立透明变体。 */
public final class AddonPipeVariants {
    public record Variant(Block source, Block glass, Block block, String name) {
        public boolean window() {
            return source instanceof GlassFluidPipeBlock;
        }
    }

    private static final List<Variant> VARIANTS = new ArrayList<>();
    private static final Map<Block, Block> SOURCES = new IdentityHashMap<>();

    private AddonPipeVariants() {
    }

    public static List<Variant> all() {
        return VARIANTS;
    }

    public static Block source(Block block) {
        return SOURCES.get(block);
    }

    public static void register(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.ITEM)) {
            return;
        }
        List<Block> sources = BuiltInRegistries.BLOCK.stream()
                .filter(block -> block instanceof FluidPipeBlock && block != AllBlocks.FLUID_PIPE.get())
                .sorted(java.util.Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()))
                .toList();
        for (Block source : sources) {
            // 每个来源的多个标准套壳候选共享组合，保留首次遇到时的注册顺序。
            var registeredGlasses = java.util.Collections.newSetFromMap(new IdentityHashMap<Block, Boolean>());
            for (Block candidate : List.copyOf(EncasingRegistry.getVariants(source))) {
                if (!(candidate instanceof EncasedPipeBlock encased)) {
                    continue;
                }
                for (var entry : DynamicCasings.SOURCE_IDS.entrySet()) {
                    // 已有套壳关系证明该裸管支持六向包壳；玻璃材质由我们的独立变体提供。
                    Block glass = entry.getKey();
                    if (!registeredGlasses.add(glass)) {
                        continue;
                    }
                    var id = BuiltInRegistries.BLOCK.getKey(source);
                    String name = "pipes/" + id.getNamespace() + "/" + id.getPath() + "/"
                            + BuiltInRegistries.BLOCK.getKey(glass).getPath();
                    var block = DynamicCasings.style(glass) == CasingStyle.GLOW
                            ? new GlowRegisteredPipe(BlockBehaviour.Properties.ofFullCopy(
                            AllBlocks.ENCASED_FLUID_PIPE.get()).noOcclusion(), glass, (FluidPipeBlock) source)
                            : new RegisteredPipe(BlockBehaviour.Properties.ofFullCopy(
                            AllBlocks.ENCASED_FLUID_PIPE.get()).noOcclusion(), glass, (FluidPipeBlock) source);
                    var key = ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, name);
                    net.minecraft.core.Registry.register(BuiltInRegistries.BLOCK, key, block);
                    event.register(Registries.ITEM, key, () -> new BlockItem(block, new Item.Properties()));
                    SOURCES.put(block, source);
                    VARIANTS.add(new Variant(source, glass, block, name));
                }
            }
        }
        // 玻璃管不实现 EncasableBlock，原生套壳常在 useItemOn 中单独处理。
        // 仅纳入已发现普通包壳管道的来源命名空间，且必须使用 Create 标准玻璃管状态。
        var namespaces = VARIANTS.stream().map(v -> BuiltInRegistries.BLOCK.getKey(v.source()).getNamespace())
                .collect(java.util.stream.Collectors.toSet());
        var windows = BuiltInRegistries.BLOCK.stream()
                .filter(block -> block instanceof GlassFluidPipeBlock
                        && !(block instanceof GlassPipes.GlassEncasedWindowPipeBlock)
                        && namespaces.contains(BuiltInRegistries.BLOCK.getKey(block).getNamespace()))
                .sorted(java.util.Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString())).toList();
        for (Block source : windows) {
            for (Block glass : DynamicCasings.SOURCE_IDS.keySet().stream()
                    .sorted(java.util.Comparator.comparing(b -> BuiltInRegistries.BLOCK.getKey(b).toString())).toList()) {
                var id = BuiltInRegistries.BLOCK.getKey(source);
                String name = "pipes/" + id.getNamespace() + "/" + id.getPath() + "/"
                        + BuiltInRegistries.BLOCK.getKey(glass).getPath();
                Block block = DynamicCasings.style(glass) == CasingStyle.GLOW
                        ? new GlowRegisteredWindow(BlockBehaviour.Properties.ofFullCopy(
                        AllBlocks.GLASS_FLUID_PIPE.get()).noOcclusion(), glass, source)
                        : new RegisteredWindow(BlockBehaviour.Properties.ofFullCopy(
                        AllBlocks.GLASS_FLUID_PIPE.get()).noOcclusion(), glass, source);
                var key = ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, name);
                net.minecraft.core.Registry.register(BuiltInRegistries.BLOCK, key, block);
                event.register(Registries.ITEM, key, () -> new BlockItem(block, new Item.Properties()));
                SOURCES.put(block, source);
                VARIANTS.add(new Variant(source, glass, block, name));
            }
        }
        CreateColorfulCasing.LOGGER.info("[AddonPipeVariants] 注册 {} 个独立玻璃包壳管道", VARIANTS.size());
        Map<String, Long> counts = VARIANTS.stream().collect(java.util.stream.Collectors.groupingBy(
                v -> BuiltInRegistries.BLOCK.getKey(v.source()).getNamespace()
                        + (v.window() ? ":glass_pipe" : ":pipe"),
                java.util.TreeMap::new, java.util.stream.Collectors.counting()));
        CreateColorfulCasing.LOGGER.info("[AddonPipeVariants] 按来源和类型统计: {}", counts);
    }

    public static void setup() {
        com.gallium0202.createcolorfulcasing.util.BlockEntitySupport.addAll(
                com.simibubi.create.AllBlockEntityTypes.GLASS_FLUID_PIPE.get(), VARIANTS.stream()
                        .filter(Variant::window).map(Variant::block).toList());
        com.gallium0202.createcolorfulcasing.util.BlockEntitySupport.addAll(
                com.simibubi.create.AllBlockEntityTypes.ENCASED_FLUID_PIPE.get(), VARIANTS.stream()
                        .filter(v -> !v.window()).map(Variant::block).toList());
        for (var variant : VARIANTS) {
            if (!variant.window() && DynamicCasings.isActive(variant.glass())) {
                EncasingRegistry.addVariant((Block & EncasableBlock) variant.source(),
                        (Block & EncasedBlock) variant.block());
            }
        }
    }

    public static boolean tryEncase(net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent event,
                                    Block glass) {
        if (event.getUsePhase() != net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK
                || event.getPlayer() == null) {
            return false;
        }
        var level = event.getLevel();
        var state = level.getBlockState(event.getPos());
        var kind = state.getBlock() instanceof GlassFluidPipeBlock
                ? EncasingVariants.Kind.GLASS_PIPE : EncasingVariants.Kind.PIPE;
        var variant = EncasingVariants.find(state.getBlock(), glass, kind);
        if (variant != null && SOURCES.containsKey(variant.block())) {
            if (!level.isClientSide) {
                if (kind == EncasingVariants.Kind.GLASS_PIPE) {
                    PipeStateUpdates.replace(level, event.getPos(), () -> BlockStateProperties.copy(
                            state, variant.block().defaultBlockState()));
                } else {
                    ((EncasedBlock) variant.block()).handleEncasing(state, level, event.getPos(),
                            event.getItemStack(), event.getPlayer(), event.getHand(),
                            new net.minecraft.world.phys.BlockHitResult(event.getUseOnContext().getClickLocation(),
                                    event.getUseOnContext().getClickedFace(), event.getPos(),
                                    event.getUseOnContext().isInside()));
                }
                GlowColors.applyOffhandDye(level, event.getPos(), level.getBlockState(event.getPos()), event.getPlayer());
                ((EncasableBlock) AllBlocks.FLUID_PIPE.get()).playEncaseSound(level, event.getPos());
            }
            event.cancelWithResult(net.minecraft.world.ItemInteractionResult.SUCCESS);
            return true;
        }
        return false;
    }

    static class RegisteredWindow extends GlassPipes.GlassEncasedWindowPipeBlock {
        private final Block source;

        RegisteredWindow(BlockBehaviour.Properties properties, Block glass, Block source) {
            super(properties, () -> glass);
            this.source = source;
        }

        @Override
        public InteractionResult onWrenched(BlockState state, UseOnContext context) {
            var level = context.getLevel();
            if (!level.isClientSide) {
                PipeStateUpdates.replace(level, context.getClickedPos(),
                        () -> BlockStateProperties.copy(state, source.defaultBlockState()));
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public net.minecraft.world.item.ItemStack getCloneItemStack(BlockState state,
                net.minecraft.world.phys.HitResult hit, net.minecraft.world.level.LevelReader level,
                net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player) {
            return source.getCloneItemStack(BlockStateProperties.copy(state, source.defaultBlockState()),
                    hit, level, pos, player);
        }

        @Override
        public com.simibubi.create.content.schematics.requirement.ItemRequirement getRequiredItems(
                BlockState state, net.minecraft.world.level.block.entity.BlockEntity be) {
            return com.simibubi.create.content.schematics.requirement.ItemRequirement.of(
                    BlockStateProperties.copy(state, source.defaultBlockState()), be);
        }
    }

    static class RegisteredPipe extends GlassPipes.GlassEncasedPipeBlock {
        private final FluidPipeBlock source;

        RegisteredPipe(BlockBehaviour.Properties properties, Block glass, FluidPipeBlock source) {
            super(properties, () -> glass);
            this.source = source;
        }

        @Override
        public InteractionResult onWrenched(BlockState state, UseOnContext context) {
            var level = context.getLevel();
            if (!level.isClientSide) {
                var pos = context.getClickedPos();
                PipeStateUpdates.replace(level, pos, () -> source.updateBlockState(
                        transferSixWayProperties(state, source.defaultBlockState()),
                        context.getClickedFace(), null, level, pos));
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public net.minecraft.world.item.ItemStack getCloneItemStack(BlockState state,
                net.minecraft.world.phys.HitResult hit, net.minecraft.world.level.LevelReader level,
                net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player) {
            return new net.minecraft.world.item.ItemStack(source);
        }

        @Override
        public com.simibubi.create.content.schematics.requirement.ItemRequirement getRequiredItems(
                BlockState state, net.minecraft.world.level.block.entity.BlockEntity be) {
            return com.simibubi.create.content.schematics.requirement.ItemRequirement.of(
                    source.defaultBlockState(), be);
        }
    }

    private static final class GlowRegisteredWindow extends RegisteredWindow {
        GlowRegisteredWindow(BlockBehaviour.Properties properties, Block glass, Block source) {
            super(properties, glass, source);
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }

    private static final class GlowRegisteredPipe extends RegisteredPipe {
        GlowRegisteredPipe(BlockBehaviour.Properties properties, Block glass, FluidPipeBlock source) {
            super(properties, glass, source);
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }
}
