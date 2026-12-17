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
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import com.gallium0202.createcolorfulcasing.util.BlockStateProperties;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;

/** 只将已有标准套壳关系扩展为独立玻璃方块；不在附属方块上保存外观。 */
public final class AddonKineticVariants {
    public record Variant(Block source, Block template, Block glass, Block block, EncasedVariants.Kind kind) {
    }

    private static final Map<Block, Variant> BY_BLOCK = new IdentityHashMap<>();
    private static final List<Variant> VARIANTS = new ArrayList<>();
    public static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateColorfulCasing.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SimpleKineticBlockEntity>> TYPE =
            TYPES.register("addon_encased_kinetic", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new SimpleKineticBlockEntity(type(), pos, state),
                    VARIANTS.stream().map(Variant::block).toArray(Block[]::new)).build(null));

    private AddonKineticVariants() {
    }

    public static BlockEntityType<SimpleKineticBlockEntity> type() {
        return TYPE.get();
    }

    public static Variant get(Block block) {
        return BY_BLOCK.get(block);
    }

    public static List<Variant> all() {
        return List.copyOf(VARIANTS);
    }

    public static void register(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.ITEM)) {
            return;
        }
        var sources = BuiltInRegistries.BLOCK.stream()
                .filter(block -> block instanceof EncasableBlock && !(block instanceof EncasedBlock)
                        && (block instanceof ShaftBlock || block instanceof ICogWheel)
                        && block != AllBlocks.SHAFT.get() && block != AllBlocks.COGWHEEL.get()
                        && block != AllBlocks.LARGE_COGWHEEL.get())
                .sorted(java.util.Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()))
                .toList();
        var glasses = DynamicCasings.SOURCE_IDS.keySet().stream()
                .sorted(java.util.Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()))
                .toList();
        for (Block source : sources) {
            for (Block template : List.copyOf(EncasingRegistry.getVariants(source))) {
                EncasedVariants.Kind kind;
                if (source instanceof ShaftBlock && template instanceof EncasedShaftBlock) {
                    kind = EncasedVariants.Kind.SHAFT;
                } else if (source instanceof ICogWheel cog && template instanceof EncasedCogwheelBlock encased
                        && cog.isLargeCog() == encased.isLargeCog()) {
                    kind = cog.isLargeCog() ? EncasedVariants.Kind.LARGE_COGWHEEL : EncasedVariants.Kind.COGWHEEL;
                } else {
                    continue;
                }
                for (Block glass : glasses) {
                    // 支持关系按具体部件和源机壳匹配，不凭同类或材质名推断。
                    if (DynamicCasings.source(glass) != ((EncasedBlock) template).getCasing()
                            || VARIANTS.stream().anyMatch(v -> v.source() == source && v.glass() == glass)) {
                        continue;
                    }
                    var properties = BlockBehaviour.Properties.ofFullCopy(template).noOcclusion();
                    boolean glow = DynamicCasings.style(glass) == CasingStyle.GLOW;
                    Block block = kind == EncasedVariants.Kind.SHAFT
                            ? (glow ? new GlowGlassShaft(properties, glass) : new GlassShaft(properties, glass))
                            : (glow ? new GlowGlassCog(properties, kind == EncasedVariants.Kind.LARGE_COGWHEEL, glass)
                                    : new GlassCog(properties, kind == EncasedVariants.Kind.LARGE_COGWHEEL, glass));
                    var id = BuiltInRegistries.BLOCK.getKey(source);
                    String path = "kinetics/" + id.getNamespace() + "/" + id.getPath() + "/"
                            + BuiltInRegistries.BLOCK.getKey(glass).getPath();
                    net.minecraft.core.Registry.register(BuiltInRegistries.BLOCK,
                            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, path), block);
                    Variant variant = new Variant(source, template, glass, block, kind);
                    VARIANTS.add(variant);
                    BY_BLOCK.put(block, variant);
                    EncasedVariants.all().add(new EncasedVariants.Variant(glass, kind, path, block));
                }
            }
        }
        CreateColorfulCasing.LOGGER.info("[AddonKineticVariants] 注册 {} 个独立玻璃套壳部件", VARIANTS.size());
    }

    public static void setup() {
        for (Variant variant : VARIANTS) {
            if (DynamicCasings.isActive(variant.glass())) {
                EncasingRegistry.addVariant((Block & EncasableBlock) variant.source(),
                        (Block & EncasedBlock) variant.block());
            }
        }
        if (!VARIANTS.isEmpty()) {
            CreateColorfulCasing.LOGGER.warn("[AddonKineticVariants] 独立变体使用标准 Create 动力行为；"
                    + "附属专属限速/负载规则尚未迁移，不保证行为等同。");
        }
    }

    private static InteractionResult remove(BlockState state, UseOnContext context) {
        if (!context.getLevel().isClientSide) {
            KineticBlockEntity.switchToBlockState(context.getLevel(), context.getClickedPos(),
                    BlockStateProperties.copy(state, get(state.getBlock()).source().defaultBlockState()));
        }
        return InteractionResult.SUCCESS;
    }

    private static ItemStack pick(BlockState state) {
        return new ItemStack(get(state.getBlock()).source());
    }

    static class GlassShaft extends EncasedVariants.GlassEncasedShaftBlock {
        GlassShaft(BlockBehaviour.Properties properties, Block glass) {
            super(properties, () -> glass);
        }

        @Override
        public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
            return type();
        }

        @Override
        public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
            return remove(state, context);
        }

        @Override
        public ItemStack getCloneItemStack(BlockState state, HitResult hit, LevelReader level, BlockPos pos,
                net.minecraft.world.entity.player.Player player) {
            return pick(state);
        }

        @Override
        public com.simibubi.create.content.schematics.requirement.ItemRequirement getRequiredItems(BlockState state, BlockEntity be) {
            return com.simibubi.create.content.schematics.requirement.ItemRequirement.of(
                    get(this).source().defaultBlockState(), be);
        }
    }

    static class GlassCog extends EncasedVariants.GlassEncasedCogwheelBlock {
        GlassCog(BlockBehaviour.Properties properties, boolean large, Block glass) {
            super(properties, large, () -> glass);
        }

        @Override
        public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
            return type();
        }

        @Override
        public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
            return remove(state, context);
        }

        @Override
        public ItemStack getCloneItemStack(BlockState state, HitResult hit, LevelReader level, BlockPos pos,
                net.minecraft.world.entity.player.Player player) {
            return pick(state);
        }

        @Override
        public com.simibubi.create.content.schematics.requirement.ItemRequirement getRequiredItems(BlockState state, BlockEntity be) {
            return com.simibubi.create.content.schematics.requirement.ItemRequirement.of(
                    get(this).source().defaultBlockState(), be);
        }
    }

    private static final class GlowGlassShaft extends GlassShaft {
        GlowGlassShaft(BlockBehaviour.Properties properties, Block glass) {
            super(properties, glass);
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }

    private static final class GlowGlassCog extends GlassCog {
        GlowGlassCog(BlockBehaviour.Properties properties, boolean large, Block glass) {
            super(properties, large, glass);
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlowColors.COLOR);
        }
    }
}
