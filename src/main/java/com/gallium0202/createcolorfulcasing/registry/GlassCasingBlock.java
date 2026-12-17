package com.gallium0202.createcolorfulcasing.registry;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.TransparentBlock;

/** 玻璃机壳：继承原版玻璃行为，名字按源机壳翻译名派生。 */
public class GlassCasingBlock extends TransparentBlock implements WeatheringGlass, IWrenchable {
    private final ResourceLocation sourceId;
    private final CasingStyle style;

    public GlassCasingBlock(Properties properties, ResourceLocation sourceId) {
        this(properties, sourceId, CasingStyle.NORMAL);
    }

    public GlassCasingBlock(Properties properties, ResourceLocation sourceId, CasingStyle style) {
        super(properties.randomTicks());
        this.sourceId = sourceId;
        this.style = style;
    }

    /** 与 Create 普通机壳一致：普通扳手不处理，潜行扳手走默认拆除。 */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.FAIL;
    }

    public ResourceLocation sourceId() {
        return sourceId;
    }

    public CasingStyle style() {
        return style;
    }

    @Override
    public boolean isRandomlyTicking(net.minecraft.world.level.block.state.BlockState state) {
        // 方块状态在数据包加载前缓存此值；此时 Patina 的氧化映射尚不存在。
        // 运行时由 changeOverTime 检查真实转换关系及配置。
        return true;
    }

    @Override
    protected void randomTick(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos,
            net.minecraft.util.RandomSource random) {
        changeOverTime(state, level, pos, random);
    }

    @Override
    public int getLightBlock(net.minecraft.world.level.block.state.BlockState state,
                             net.minecraft.world.level.BlockGetter level,
                             net.minecraft.core.BlockPos pos) {
        return style == CasingStyle.TINTED ? level.getMaxLightLevel() : super.getLightBlock(state, level, pos);
    }

    @Override
    public boolean propagatesSkylightDown(net.minecraft.world.level.block.state.BlockState state,
                                          net.minecraft.world.level.BlockGetter level,
                                          net.minecraft.core.BlockPos pos) {
        return style != CasingStyle.TINTED && super.propagatesSkylightDown(state, level, pos);
    }

    @Override
    public int getLightEmission(net.minecraft.world.level.block.state.BlockState state,
                                net.minecraft.world.level.BlockGetter level,
                                net.minecraft.core.BlockPos pos) {
        return style == CasingStyle.GLOW ? 15 : super.getLightEmission(state, level, pos);
    }

    @Override
    public float getShadeBrightness(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return 1.0f;
    }

    @Override
    public boolean skipRendering(net.minecraft.world.level.block.state.BlockState state,
                                 net.minecraft.world.level.block.state.BlockState adjacent,
                                 net.minecraft.core.Direction side) {
        net.minecraft.world.level.block.Block block = adjacent.getBlock();
        GlassPipes.Variant pipe = GlassPipes.byGlass(this);
        if (pipe != null && (block == pipe.normal() || block == pipe.window())) {
            return true;
        }
        if (block instanceof com.simibubi.create.content.decoration.encasing.EncasedBlock encased
                && encased.getCasing() == this) {
            return EncasedFaces.isFullFace(adjacent, side.getOpposite());
        }
        return super.skipRendering(state, adjacent, side);
    }

    public Block source() {
        return BuiltInRegistries.BLOCK.get(sourceId);
    }

    @Override
    public MutableComponent getName() {
        return styledName(sourceId, style);
    }

    /** 普通 / 通透 / 白色染色共用同一套源名派生规则。 */
    public static MutableComponent styledName(ResourceLocation sourceId, CasingStyle style) {
        MutableComponent name = displayName(sourceId);
        String text = name.getString();
        if (style == CasingStyle.CLEAR) {
            text = text.replace("玻璃机壳", "通透玻璃机壳")
                    .replace("Glass Casing", "Clear Glass Casing");
        } else if (style.glow()) {
            text = text.contains("玻璃机壳")
                    ? text.replace("玻璃机壳", "辉光机壳")
                    : text.replace("玻璃", "辉光");
            text = text.contains("Glass Casing")
                    ? text.replace("Glass Casing", "Nixie Casing")
                    : text.replace("Glass", "Nixie");
        } else if (style.stained()) {
            text = text.contains("玻璃机壳")
                    ? text.replace("玻璃机壳", style.displayNameZh() + "玻璃机壳")
                    : text.replace("玻璃", style.displayNameZh() + "玻璃");
            text = text.contains("Glass Casing")
                    ? text.replace("Glass Casing", style.displayNameEn() + " Glass Casing")
                    : text.replace("Glass", style.displayNameEn() + " Glass");
        }
        return Component.literal(text);
    }

    public static MutableComponent displayName(ResourceLocation sourceId) {
        Block source = BuiltInRegistries.BLOCK.get(sourceId);
        String name = source != null ? source.getName().getString() : sourceId.getPath();
        String[][] words = {
                {"机壳", "玻璃机壳"},
                {"機殼", "玻璃機殼"},
                {"Casing", "Glass Casing"},
                {"casing", "glass casing"},
        };
        for (String[] pair : words) {
            if (name.contains(pair[0])) {
                return Component.literal(name.replace(pair[0], pair[1]));
            }
        }
        return Component.translatable("block.create_colorful_casing.glass_casing.name",
                source != null ? source.getName() : Component.literal(name));
    }
}
