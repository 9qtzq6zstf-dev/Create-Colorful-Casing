package com.gallium0202.createcolorfulcasing.registry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.EncasableBlock;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** 为每个玻璃机壳动态注册 Create 的套壳变体。 */
public final class EncasedVariants {
    public enum Kind {
        SHAFT("_encased_shaft"),
        COGWHEEL("_encased_cogwheel"),
        LARGE_COGWHEEL("_encased_large_cogwheel");

        private final String suffix;

        Kind(String suffix) {
            this.suffix = suffix;
        }
    }

    public record Variant(Block glass, Kind kind, String path, Block block) {
    }

    private static final List<Variant> VARIANTS = new ArrayList<>();

    private EncasedVariants() {
    }

    public static void register(RegisterEvent event, Block glass, String glassName) {
        if (!event.getRegistryKey().equals(Registries.ITEM)) {
            return;
        }
        boolean glow = DynamicCasings.style(glass) == CasingStyle.GLOW;
        Block shaft = glow
                ? new GlowBlocks.Shaft(BlockBehaviour.Properties.ofFullCopy(AllBlocks.SHAFT.get()).noOcclusion(), () -> glass)
                : new GlassEncasedShaftBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.SHAFT.get()).noOcclusion(), () -> glass);
        registerBlock(event, glass, Kind.SHAFT, glassName + Kind.SHAFT.suffix, shaft);

        Block cog = glow
                ? new GlowBlocks.Cogwheel(BlockBehaviour.Properties.ofFullCopy(AllBlocks.COGWHEEL.get()).noOcclusion(), false, () -> glass)
                : new GlassEncasedCogwheelBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.COGWHEEL.get()).noOcclusion(), false, () -> glass);
        registerBlock(event, glass, Kind.COGWHEEL, glassName + Kind.COGWHEEL.suffix, cog);

        Block large = glow
                ? new GlowBlocks.Cogwheel(BlockBehaviour.Properties.ofFullCopy(AllBlocks.LARGE_COGWHEEL.get()).noOcclusion(), true, () -> glass)
                : new GlassEncasedCogwheelBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.LARGE_COGWHEEL.get()).noOcclusion(), true, () -> glass);
        registerBlock(event, glass, Kind.LARGE_COGWHEEL, glassName + Kind.LARGE_COGWHEEL.suffix, large);
    }

    private static void registerBlock(RegisterEvent event, Block glass, Kind kind, String path, Block block) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                com.gallium0202.createcolorfulcasing.CreateColorfulCasing.MODID, path);
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, id, block);
        VARIANTS.add(new Variant(glass, kind, path, block));
    }

    public static List<Variant> all() {
        return VARIANTS;
    }

    /** 复用 Create 的 BE 类型，保持飞轮渲染；validBlocks 里补上我们的方块。 */
    public static class GlassEncasedShaftBlock extends EncasedShaftBlock {
        @Override
        public void handleEncasing(BlockState state, net.minecraft.world.level.Level level,
                                   net.minecraft.core.BlockPos pos,
                                   net.minecraft.world.item.ItemStack heldItem,
                                   net.minecraft.world.entity.player.Player player,
                                   net.minecraft.world.InteractionHand hand,
                                   net.minecraft.world.phys.BlockHitResult ray) {
            super.handleEncasing(state, level, pos, heldItem, player, hand, ray);
            GlowColors.applyOffhandDye(level, pos, level.getBlockState(pos), player);
        }

        @Override
        public int getLightEmission(BlockState state, net.minecraft.world.level.BlockGetter level,
                                    net.minecraft.core.BlockPos pos) {
            return DynamicCasings.style(getCasing()) == CasingStyle.GLOW
                    ? 15 : super.getLightEmission(state, level, pos);
        }

        @Override
        public int getLightBlock(BlockState state, net.minecraft.world.level.BlockGetter level,
                                 net.minecraft.core.BlockPos pos) {
            return DynamicCasings.style(getCasing()) == CasingStyle.TINTED
                    ? level.getMaxLightLevel() : super.getLightBlock(state, level, pos);
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state, net.minecraft.world.level.BlockGetter level,
                                              net.minecraft.core.BlockPos pos) {
            return DynamicCasings.style(getCasing()) != CasingStyle.TINTED
                    && super.propagatesSkylightDown(state, level, pos);
        }

        @Override
        public net.minecraft.network.chat.MutableComponent getName() {
            return EncasingNames.name(this);
        }

        public GlassEncasedShaftBlock(BlockBehaviour.Properties properties,
                                      java.util.function.Supplier<Block> casing) {
            super(properties, casing);
        }

        @Override
        public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
            return AllBlockEntityTypes.ENCASED_SHAFT.get();
        }

        @Override
        public boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
            Block block = adjacent.getBlock();
            // 包壳之间：只剔除沿自身轴向的接触面；侧面保留
            if (block instanceof EncasedShaftBlock || block instanceof EncasedCogwheelBlock) {
                return side.getAxis() == state.getValue(
                        com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS);
            }
            // 包壳与机壳：仅同种玻璃机壳 + 完整面
            return block == getCasing() && EncasedFaces.isFullFace(state, side);
        }
    }

    public static class GlassEncasedCogwheelBlock extends EncasedCogwheelBlock {
        @Override
        public void handleEncasing(BlockState state, net.minecraft.world.level.Level level,
                                   net.minecraft.core.BlockPos pos,
                                   net.minecraft.world.item.ItemStack heldItem,
                                   net.minecraft.world.entity.player.Player player,
                                   net.minecraft.world.InteractionHand hand,
                                   net.minecraft.world.phys.BlockHitResult ray) {
            super.handleEncasing(state, level, pos, heldItem, player, hand, ray);
            GlowColors.applyOffhandDye(level, pos, level.getBlockState(pos), player);
        }

        @Override
        public int getLightEmission(BlockState state, net.minecraft.world.level.BlockGetter level,
                                    net.minecraft.core.BlockPos pos) {
            return DynamicCasings.style(getCasing()) == CasingStyle.GLOW
                    ? 15 : super.getLightEmission(state, level, pos);
        }

        @Override
        public int getLightBlock(BlockState state, net.minecraft.world.level.BlockGetter level,
                                 net.minecraft.core.BlockPos pos) {
            return DynamicCasings.style(getCasing()) == CasingStyle.TINTED
                    ? level.getMaxLightLevel() : super.getLightBlock(state, level, pos);
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state, net.minecraft.world.level.BlockGetter level,
                                              net.minecraft.core.BlockPos pos) {
            return DynamicCasings.style(getCasing()) != CasingStyle.TINTED
                    && super.propagatesSkylightDown(state, level, pos);
        }

        @Override
        public net.minecraft.network.chat.MutableComponent getName() {
            return EncasingNames.name(this);
        }

        public GlassEncasedCogwheelBlock(BlockBehaviour.Properties properties, boolean large,
                                         java.util.function.Supplier<Block> casing) {
            super(properties, large, casing);
        }

        @Override
        public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
            return isLarge ? AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get()
                    : AllBlockEntityTypes.ENCASED_COGWHEEL.get();
        }

        @Override
        public boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
            Block block = adjacent.getBlock();
            // 包壳之间：只剔除沿自身轴向的接触面；侧面保留
            if (block instanceof EncasedShaftBlock || block instanceof EncasedCogwheelBlock) {
                return side.getAxis() == state.getValue(
                        com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS);
            }
            // 包壳与机壳：仅同种玻璃机壳 + 完整面
            return block == getCasing() && EncasedFaces.isFullFace(state, side);
        }
    }

    /** 必须在方块注册完成后调用。 */
    public static void addToCreate(FMLCommonSetupEvent event) {
        GlassPipes.addToCreate(event);
        event.enqueueWork(() -> {
            // 分别快照各目标的原有支持，避免我们随后添加的变体影响判断。
            java.util.Map<Kind, Set<Block>> supported = new java.util.EnumMap<>(Kind.class);
            for (Kind kind : Kind.values()) {
                Block target = switch (kind) {
                    case SHAFT -> AllBlocks.SHAFT.get();
                    case COGWHEEL -> AllBlocks.COGWHEEL.get();
                    case LARGE_COGWHEEL -> AllBlocks.LARGE_COGWHEEL.get();
                };
                Set<Block> casings = new HashSet<>();
                for (Block variant : EncasingRegistry.getVariants(target)) {
                    if (variant instanceof EncasedBlock encased) {
                        casings.add(encased.getCasing());
                    }
                }
                supported.put(kind, casings);
            }

            // 所有已注册变体都要补进 BE 的 validBlocks，避免旧存档里残留方块报错
            for (Kind kind : Kind.values()) {
                BlockEntityType<?> type = switch (kind) {
                    case SHAFT -> AllBlockEntityTypes.ENCASED_SHAFT.get();
                    case COGWHEEL -> AllBlockEntityTypes.ENCASED_COGWHEEL.get();
                    case LARGE_COGWHEEL -> AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get();
                };
                com.gallium0202.createcolorfulcasing.util.BlockEntitySupport.addAll(type, VARIANTS.stream()
                        .filter(v -> v.kind() == kind && AddonKineticVariants.get(v.block()) == null)
                        .map(Variant::block).toList());
            }

            int added = 0;
            for (Variant variant : VARIANTS) {
                if (AddonKineticVariants.get(variant.block()) != null) {
                    continue;
                }
                Block source = DynamicCasings.source(variant.glass());
                if (source == null || !supported.get(variant.kind()).contains(source)) {
                    continue;
                }
                switch (variant.kind()) {
                    case SHAFT -> {
                        EncasingRegistry.addVariant(
                                (Block & EncasableBlock) AllBlocks.SHAFT.get(),
                                (Block & EncasedBlock) variant.block());
                    }
                    case COGWHEEL -> {
                        EncasingRegistry.addVariant(
                                (Block & EncasableBlock) AllBlocks.COGWHEEL.get(),
                                (Block & EncasedBlock) variant.block());
                    }
                    case LARGE_COGWHEEL -> {
                        EncasingRegistry.addVariant(
                                (Block & EncasableBlock) AllBlocks.LARGE_COGWHEEL.get(),
                                (Block & EncasedBlock) variant.block());
                    }
                }
                added++;
            }
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                    "[EncasedVariants] 启用 {} / {} 个套壳变体", added, VARIANTS.size());
        });
    }

}
