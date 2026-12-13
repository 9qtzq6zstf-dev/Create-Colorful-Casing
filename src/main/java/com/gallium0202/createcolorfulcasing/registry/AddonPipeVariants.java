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
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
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
            for (Block candidate : List.copyOf(EncasingRegistry.getVariants(source))) {
                if (!(candidate instanceof EncasedPipeBlock encased)) {
                    continue;
                }
                for (var entry : DynamicCasings.SOURCE_IDS.entrySet()) {
                    // 已有套壳关系证明该裸管支持六向包壳；玻璃材质由我们的独立变体提供。
                    Block glass = entry.getKey();
                    if (VARIANTS.stream().anyMatch(v -> v.source() == source && v.glass() == glass)) {
                        continue;
                    }
                    var id = BuiltInRegistries.BLOCK.getKey(source);
                    String name = "pipes/" + id.getNamespace() + "/" + id.getPath() + "/"
                            + BuiltInRegistries.BLOCK.getKey(glass).getPath();
                    var block = new RegisteredPipe(BlockBehaviour.Properties.ofFullCopy(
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
                Block block = new RegisteredWindow(BlockBehaviour.Properties.ofFullCopy(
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
        for (var variant : VARIANTS) {
            GlassPipes.addValid(variant.window() ? com.simibubi.create.AllBlockEntityTypes.GLASS_FLUID_PIPE.get()
                    : com.simibubi.create.AllBlockEntityTypes.ENCASED_FLUID_PIPE.get(), variant.block());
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
        for (var variant : VARIANTS) {
            if (variant.source() != state.getBlock() || variant.glass() != glass) {
                continue;
            }
            if (!level.isClientSide) {
                if (variant.window()) {
                    FluidTransportBehaviour.cacheFlows(level, event.getPos());
                    level.setBlockAndUpdate(event.getPos(), AddonKineticVariants.copyProperties(
                            state, variant.block().defaultBlockState()));
                    FluidTransportBehaviour.loadFlows(level, event.getPos());
                } else {
                ((EncasedBlock) variant.block()).handleEncasing(state, level, event.getPos(),
                        event.getItemStack(), event.getPlayer(), event.getHand(),
                        new net.minecraft.world.phys.BlockHitResult(event.getUseOnContext().getClickLocation(),
                                event.getUseOnContext().getClickedFace(), event.getPos(),
                                event.getUseOnContext().isInside()));
                }
                ((EncasableBlock) AllBlocks.FLUID_PIPE.get()).playEncaseSound(level, event.getPos());
            }
            event.cancelWithResult(net.minecraft.world.ItemInteractionResult.SUCCESS);
            return true;
        }
        return false;
    }

    private static final class RegisteredWindow extends GlassPipes.GlassEncasedWindowPipeBlock {
        private final Block source;

        RegisteredWindow(BlockBehaviour.Properties properties, Block glass, Block source) {
            super(properties, () -> glass);
            this.source = source;
        }

        @Override
        public InteractionResult onWrenched(BlockState state, UseOnContext context) {
            var level = context.getLevel();
            if (!level.isClientSide) {
                FluidTransportBehaviour.cacheFlows(level, context.getClickedPos());
                level.setBlockAndUpdate(context.getClickedPos(),
                        AddonKineticVariants.copyProperties(state, source.defaultBlockState()));
                FluidTransportBehaviour.loadFlows(level, context.getClickedPos());
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public net.minecraft.world.item.ItemStack getCloneItemStack(BlockState state,
                net.minecraft.world.phys.HitResult hit, net.minecraft.world.level.LevelReader level,
                net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player) {
            return source.getCloneItemStack(AddonKineticVariants.copyProperties(state, source.defaultBlockState()),
                    hit, level, pos, player);
        }

        @Override
        public com.simibubi.create.content.schematics.requirement.ItemRequirement getRequiredItems(
                BlockState state, net.minecraft.world.level.block.entity.BlockEntity be) {
            return com.simibubi.create.content.schematics.requirement.ItemRequirement.of(
                    AddonKineticVariants.copyProperties(state, source.defaultBlockState()), be);
        }
    }

    private static final class RegisteredPipe extends GlassPipes.GlassEncasedPipeBlock {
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
                FluidTransportBehaviour.cacheFlows(level, pos);
                level.setBlockAndUpdate(pos, source.updateBlockState(
                        transferSixWayProperties(state, source.defaultBlockState()),
                        context.getClickedFace(), null, level, pos));
                FluidTransportBehaviour.loadFlows(level, pos);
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
}
