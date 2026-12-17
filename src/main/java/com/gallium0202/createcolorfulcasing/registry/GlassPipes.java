package com.gallium0202.createcolorfulcasing.registry;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.EncasableBlock;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** 为每个玻璃机壳注册普通包壳管道与开窗包壳直管。 */
public final class GlassPipes {
    public record Variant(Block glass, Block normal, Block window, String name) {
    }

    private static final List<Variant> VARIANTS = new ArrayList<>();
    private static final Map<Block, Variant> BY_GLASS = new IdentityHashMap<>();

    private GlassPipes() {
    }

    public static void register(RegisterEvent event, Block glass, String glassName) {
        if (!event.getRegistryKey().equals(Registries.ITEM)) {
            return;
        }
        String normalName = glassName + "_glass_encased_pipe";
        String windowName = glassName + "_glass_encased_window_pipe";

        boolean glow = DynamicCasings.style(glass) == CasingStyle.GLOW;
        Block normal = glow
                ? new GlowBlocks.Pipe(BlockBehaviour.Properties.ofFullCopy(AllBlocks.ENCASED_FLUID_PIPE.get()).noOcclusion(),
                        () -> glass)
                : new GlassEncasedPipeBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.ENCASED_FLUID_PIPE.get()).noOcclusion(),
                        () -> glass);
        registerBlock(event, normalName, normal);

        Block window = glow
                ? new GlowBlocks.WindowPipe(BlockBehaviour.Properties.ofFullCopy(AllBlocks.GLASS_FLUID_PIPE.get()).noOcclusion(),
                        () -> glass)
                : new GlassEncasedWindowPipeBlock(BlockBehaviour.Properties.ofFullCopy(AllBlocks.GLASS_FLUID_PIPE.get()).noOcclusion(),
                        () -> glass);
        registerBlock(event, windowName, window);

        Variant variant = new Variant(glass, normal, window, glassName);
        VARIANTS.add(variant);
        BY_GLASS.put(glass, variant);
    }

    private static void registerBlock(RegisterEvent event, String name, Block block) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, name);
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, id, block);
        event.register(Registries.ITEM, id, () -> new BlockItem(block, new Item.Properties()));
    }

    public static List<Variant> all() {
        return VARIANTS;
    }

    public static Variant byGlass(Block glass) {
        return BY_GLASS.get(glass);
    }

    public static Variant byBlock(Block block) {
        for (Variant variant : VARIANTS) {
            if (variant.normal() == block || variant.window() == block) {
                return variant;
            }
        }
        return null;
    }

    /** 复用 Create 的 BE 与包壳注册表。 */
    public static void addToCreate(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            com.gallium0202.createcolorfulcasing.util.BlockEntitySupport.addAll(
                    AllBlockEntityTypes.ENCASED_FLUID_PIPE.get(), VARIANTS.stream().map(Variant::normal).toList());
            com.gallium0202.createcolorfulcasing.util.BlockEntitySupport.addAll(
                    AllBlockEntityTypes.GLASS_FLUID_PIPE.get(), VARIANTS.stream().map(Variant::window).toList());
            for (Variant variant : VARIANTS) {
                // 隐藏只限制新套壳；存档中的所有变体仍须能加载方块实体。
                if (!DynamicCasings.isActive(variant.glass())) {
                    continue;
                }
                EncasingRegistry.addVariant(
                        (Block & EncasableBlock) AllBlocks.FLUID_PIPE.get(),
                        (Block & EncasedBlock) variant.normal());
            }
            CreateColorfulCasing.LOGGER.info("[GlassPipes] 注册 {} 个玻璃包壳管道", VARIANTS.size());
        });
    }


    public static class GlassEncasedPipeBlock extends EncasedPipeBlock implements WeatheringGlass {
        @Override
        public void handleEncasing(BlockState state, Level level, BlockPos pos,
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
        public net.minecraft.network.chat.MutableComponent getName() {
            return EncasingNames.name(this);
        }

        @Override
        public net.minecraft.world.level.block.WeatheringCopper.WeatherState getAge() {
            return WeatheringCompat.age(defaultBlockState());
        }

        @Override
        public java.util.Optional<BlockState> getNext(BlockState state) {
            return WeatheringCompat.transition(state, WeatheringCompat.Action.NEXT);
        }

        @Override
        public void changeOverTime(BlockState state, net.minecraft.server.level.ServerLevel level,
                BlockPos pos, net.minecraft.util.RandomSource random) {
            WeatheringGlass.super.changeOverTime(state, level, pos, random);
        }
        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return true;
        }

        @Override
        protected void randomTick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
                net.minecraft.util.RandomSource random) {
            changeOverTime(state, level, pos, random);
        }
        public GlassEncasedPipeBlock(BlockBehaviour.Properties properties,
                                     java.util.function.Supplier<Block> casing) {
            super(properties.randomTicks(), casing);
        }

        @Override
        public BlockEntityType<? extends FluidPipeBlockEntity> getBlockEntityType() {
            return AllBlockEntityTypes.ENCASED_FLUID_PIPE.get();
        }

        @Override
        public int getLightBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            return DynamicCasings.style(getCasing()) == CasingStyle.TINTED
                    ? level.getMaxLightLevel() : 0;
        }

        @Override
        public float getShadeBrightness(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            return 1.0f;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            return DynamicCasings.style(getCasing()) != CasingStyle.TINTED;
        }

    }

    public static class GlassEncasedWindowPipeBlock extends GlassFluidPipeBlock implements EncasedBlock, WeatheringGlass {
        @Override
        public int getLightEmission(BlockState state, net.minecraft.world.level.BlockGetter level,
                                    net.minecraft.core.BlockPos pos) {
            return DynamicCasings.style(getCasing()) == CasingStyle.GLOW
                    ? 15 : super.getLightEmission(state, level, pos);
        }

        @Override
        public net.minecraft.network.chat.MutableComponent getName() {
            return EncasingNames.name(this);
        }

        // Patina 通过 Mixin 给父类添加 PatinaBlock，必须显式覆盖，避免运行时默认方法冲突。
        @Override
        public net.minecraft.world.level.block.WeatheringCopper.WeatherState getAge() {
            return WeatheringCompat.age(defaultBlockState());
        }

        @Override
        public java.util.Optional<BlockState> getNext(BlockState state) {
            return WeatheringCompat.transition(state, WeatheringCompat.Action.NEXT);
        }

        @Override
        public void changeOverTime(BlockState state, net.minecraft.server.level.ServerLevel level,
                BlockPos pos, net.minecraft.util.RandomSource random) {
            WeatheringGlass.super.changeOverTime(state, level, pos, random);
        }
        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return true;
        }

        @Override
        protected void randomTick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos,
                net.minecraft.util.RandomSource random) {
            changeOverTime(state, level, pos, random);
        }
        private final java.util.function.Supplier<Block> casing;

        public GlassEncasedWindowPipeBlock(BlockBehaviour.Properties properties,
                                           java.util.function.Supplier<Block> casing) {
            super(properties.randomTicks());
            this.casing = casing;
        }

        @Override
        public Block getCasing() {
            return casing.get();
        }

        // 包壳后外形是完整机壳，不能继续使用 AxisPipeBlock 的细管形状。
        @Override
        public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
                net.minecraft.world.level.BlockGetter level, BlockPos pos,
                net.minecraft.world.phys.shapes.CollisionContext context) {
            return net.minecraft.world.phys.shapes.Shapes.block();
        }

        @Override
        public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState state,
                net.minecraft.world.level.BlockGetter level, BlockPos pos,
                net.minecraft.world.phys.shapes.CollisionContext context) {
            return net.minecraft.world.phys.shapes.Shapes.block();
        }

        @Override
        public BlockEntityType<? extends StraightPipeBlockEntity> getBlockEntityType() {
            return AllBlockEntityTypes.GLASS_FLUID_PIPE.get();
        }

        @Override
        public int getLightBlock(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            return DynamicCasings.style(getCasing()) == CasingStyle.TINTED
                    ? level.getMaxLightLevel() : 0;
        }

        @Override
        public float getShadeBrightness(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            return 1.0f;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            return DynamicCasings.style(getCasing()) != CasingStyle.TINTED
                    && !state.getValue(BlockStateProperties.WATERLOGGED);
        }

        @Override
        public InteractionResult onWrenched(BlockState state, UseOnContext context) {
            Level level = context.getLevel();
            BlockPos pos = context.getClickedPos();
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            com.gallium0202.createcolorfulcasing.util.PipeStateUpdates.replace(level, pos,
                    () -> AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
                    .setValue(GlassFluidPipeBlock.AXIS, state.getValue(GlassFluidPipeBlock.AXIS))
                    .setValue(GlassFluidPipeBlock.ALT, state.getValue(GlassFluidPipeBlock.ALT))
                    .setValue(BlockStateProperties.WATERLOGGED,
                            state.getValue(BlockStateProperties.WATERLOGGED)));
            return InteractionResult.SUCCESS;
        }
    }
}
