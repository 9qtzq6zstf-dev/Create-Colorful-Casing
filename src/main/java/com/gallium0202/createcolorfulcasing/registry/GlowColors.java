package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** 辉光机壳的颜色状态；0 表示无染色，1..16 对应原版染料。 */
public final class GlowColors {
    public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 16);

    private GlowColors() {
    }

    public static int color(BlockState state) {
        return state.hasProperty(COLOR) ? state.getValue(COLOR) : 0;
    }

    public static BlockState withColor(BlockState state, int color) {
        return state.hasProperty(COLOR)
                ? state.setValue(COLOR, Math.max(0, Math.min(16, color))) : state;
    }

    public static CasingStyle style(int color) {
        if (color <= 0) {
            return CasingStyle.GLOW;
        }
        return style(DyeColor.byId(color - 1));
    }

    public static CasingStyle style(BlockState state) {
        return style(color(state));
    }

    public static CasingStyle style(DyeColor dye) {
        return switch (dye) {
            case WHITE -> CasingStyle.WHITE_STAINED;
            case LIGHT_GRAY -> CasingStyle.LIGHT_GRAY_STAINED;
            case GRAY -> CasingStyle.GRAY_STAINED;
            case BLACK -> CasingStyle.BLACK_STAINED;
            case BROWN -> CasingStyle.BROWN_STAINED;
            case RED -> CasingStyle.RED_STAINED;
            case ORANGE -> CasingStyle.ORANGE_STAINED;
            case YELLOW -> CasingStyle.YELLOW_STAINED;
            case LIME -> CasingStyle.LIME_STAINED;
            case GREEN -> CasingStyle.GREEN_STAINED;
            case CYAN -> CasingStyle.CYAN_STAINED;
            case LIGHT_BLUE -> CasingStyle.LIGHT_BLUE_STAINED;
            case BLUE -> CasingStyle.BLUE_STAINED;
            case PURPLE -> CasingStyle.PURPLE_STAINED;
            case MAGENTA -> CasingStyle.MAGENTA_STAINED;
            case PINK -> CasingStyle.PINK_STAINED;
        };
    }

    public static int dyeValue(DyeColor dye) {
        return dye.getId() + 1;
    }

    public static boolean isGlow(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof GlassCasingBlock glass) {
            return DynamicCasings.style(glass) == CasingStyle.GLOW;
        }
        var variant = EncasingVariants.get(block);
        return variant != null && DynamicCasings.style(variant.glass()) == CasingStyle.GLOW;
    }

    public static boolean sameColor(BlockState a, BlockState b) {
        return color(a) == color(b);
    }

    /** 若玩家副手拿着染料，把当前辉光状态立即染成对应颜色。 */
    public static void applyOffhandDye(Level level, BlockPos pos, BlockState state, Player player) {
        if (level == null || level.isClientSide || player == null) {
            return;
        }
        if (!(player.getOffhandItem().getItem() instanceof DyeItem dye)) {
            return;
        }
        if (!isGlow(state) || !state.hasProperty(COLOR)) {
            return;
        }
        level.setBlockAndUpdate(pos, withColor(state, dyeValue(dye.getDyeColor())));
    }
}
