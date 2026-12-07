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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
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
        if (!event.getRegistryKey().equals(Registries.BLOCK)) {
            return;
        }
        Block shaft = new GlassEncasedShaftBlock(
                BlockBehaviour.Properties.ofFullCopy(AllBlocks.SHAFT.get()).noOcclusion(), () -> glass);
        registerBlock(event, glass, Kind.SHAFT, glassName + Kind.SHAFT.suffix, shaft);

        Block cog = new GlassEncasedCogwheelBlock(
                BlockBehaviour.Properties.ofFullCopy(AllBlocks.COGWHEEL.get()).noOcclusion(), false, () -> glass);
        registerBlock(event, glass, Kind.COGWHEEL, glassName + Kind.COGWHEEL.suffix, cog);

        Block large = new GlassEncasedCogwheelBlock(
                BlockBehaviour.Properties.ofFullCopy(AllBlocks.LARGE_COGWHEEL.get()).noOcclusion(), true, () -> glass);
        registerBlock(event, glass, Kind.LARGE_COGWHEEL, glassName + Kind.LARGE_COGWHEEL.suffix, large);
    }

    private static void registerBlock(RegisterEvent event, Block glass, Kind kind, String path, Block block) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                com.gallium0202.createcolorfulcasing.CreateColorfulCasing.MODID, path);
        event.register(Registries.BLOCK, id, () -> block);
        VARIANTS.add(new Variant(glass, kind, path, block));
    }

    public static List<Variant> all() {
        return VARIANTS;
    }

    /** 复用 Create 的 BE 类型，保持飞轮渲染；validBlocks 里补上我们的方块。 */
    public static class GlassEncasedShaftBlock extends EncasedShaftBlock {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty TOP =
                net.minecraft.world.level.block.state.properties.BooleanProperty.create("top");
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty BOTTOM =
                net.minecraft.world.level.block.state.properties.BooleanProperty.create("bottom");

        public GlassEncasedShaftBlock(BlockBehaviour.Properties properties,
                                      java.util.function.Supplier<Block> casing) {
            super(properties, casing);
            registerDefaultState(defaultBlockState().setValue(TOP, false).setValue(BOTTOM, false));
        }

        @Override
        protected void createBlockStateDefinition(
                net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TOP, BOTTOM);
        }

        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            if (state == null) {
                return null;
            }
            Direction.Axis axis = state.getValue(
                    com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS);
            BlockPos pos = context.getClickedPos();
            return state.setValue(TOP, isShaftAt(context.getLevel(), pos.relative(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE))))
                    .setValue(BOTTOM, isShaftAt(context.getLevel(), pos.relative(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE))));
        }

        @Override
        public void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                            BlockState oldState, boolean movedByPiston) {
            super.onPlace(state, level, pos, oldState, movedByPiston);
            refresh(state, level, pos);
        }

        @Override
        public void neighborChanged(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                                    Block block, BlockPos fromPos, boolean isMoving) {
            super.neighborChanged(state, level, pos, block, fromPos, isMoving);
            refresh(state, level, pos);
        }

        private static void refresh(BlockState state, net.minecraft.world.level.Level level, BlockPos pos) {
            Direction.Axis axis = state.getValue(
                    com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS);
            boolean top = isShaftAt(level, pos.relative(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)));
            boolean bottom = isShaftAt(level, pos.relative(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE)));
            if (state.getValue(TOP) != top || state.getValue(BOTTOM) != bottom) {
                level.setBlock(pos, state.setValue(TOP, top).setValue(BOTTOM, bottom), 2);
            }
        }

        private static boolean isShaftAt(net.minecraft.world.level.Level level, BlockPos pos) {
            Block block = level.getBlockState(pos).getBlock();
            return block instanceof EncasedShaftBlock
                    || block instanceof com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
        }

        @Override
        public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
            return AllBlockEntityTypes.ENCASED_SHAFT.get();
        }
    }

    public static class GlassEncasedCogwheelBlock extends EncasedCogwheelBlock {
        public GlassEncasedCogwheelBlock(BlockBehaviour.Properties properties, boolean large,
                                         java.util.function.Supplier<Block> casing) {
            super(properties, large, casing);
        }

        @Override
        public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
            return isLarge ? AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get()
                    : AllBlockEntityTypes.ENCASED_COGWHEEL.get();
        }
    }

    /** 必须在方块注册完成后调用。 */
    public static void addToCreate(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Set<Block> supported = new HashSet<>();
            for (Block target : new Block[]{
                    AllBlocks.SHAFT.get(), AllBlocks.COGWHEEL.get(), AllBlocks.LARGE_COGWHEEL.get()}) {
                for (Block variant : EncasingRegistry.getVariants(target)) {
                    if (variant instanceof EncasedBlock encased) {
                        supported.add(encased.getCasing());
                    }
                }
            }

            // 所有已注册变体都要补进 BE 的 validBlocks，避免旧存档里残留方块报错
            for (Variant variant : VARIANTS) {
                switch (variant.kind()) {
                    case SHAFT -> addValid(AllBlockEntityTypes.ENCASED_SHAFT.get(), variant.block());
                    case COGWHEEL -> addValid(AllBlockEntityTypes.ENCASED_COGWHEEL.get(), variant.block());
                    case LARGE_COGWHEEL -> addValid(
                            AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get(), variant.block());
                }
            }

            int added = 0;
            for (Variant variant : VARIANTS) {
                Block source = DynamicCasings.source(variant.glass());
                if (source == null || !supported.contains(source)) {
                    continue;
                }
                switch (variant.kind()) {
                    case SHAFT -> {
                        EncasingRegistry.addVariant(
                                (Block & EncasableBlock) AllBlocks.SHAFT.get(),
                                (Block & EncasedBlock) variant.block());
                        addValid(AllBlockEntityTypes.ENCASED_SHAFT.get(), variant.block());
                    }
                    case COGWHEEL -> {
                        EncasingRegistry.addVariant(
                                (Block & EncasableBlock) AllBlocks.COGWHEEL.get(),
                                (Block & EncasedBlock) variant.block());
                        addValid(AllBlockEntityTypes.ENCASED_COGWHEEL.get(), variant.block());
                    }
                    case LARGE_COGWHEEL -> {
                        EncasingRegistry.addVariant(
                                (Block & EncasableBlock) AllBlocks.LARGE_COGWHEEL.get(),
                                (Block & EncasedBlock) variant.block());
                        addValid(AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get(), variant.block());
                    }
                }
                added++;
            }
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                    "[EncasedVariants] 启用 {} / {} 个套壳变体", added, VARIANTS.size());
        });
    }

    private static void addValid(BlockEntityType<?> type, Block block) {
        try {
            java.lang.reflect.Field field = BlockEntityType.class.getDeclaredField("validBlocks");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.Set<Block> current = (java.util.Set<Block>) field.get(type);
            java.util.Set<Block> mutable = new java.util.HashSet<>(current);
            mutable.add(block);
            field.set(type, java.util.Collections.unmodifiableSet(mutable));
        } catch (Exception e) {
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.warn(
                    "[EncasedVariants] 无法把 {} 加入 {} 的 validBlocks", block, type, e);
        }
    }
}
