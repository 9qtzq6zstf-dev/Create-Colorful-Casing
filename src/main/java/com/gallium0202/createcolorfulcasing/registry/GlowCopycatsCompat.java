package com.gallium0202.createcolorfulcasing.registry;

import java.lang.reflect.Method;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.fml.ModList;

/** Create: Copycats+ 可选兼容；全部通过反射，不把 Copycats+ 变成必需依赖。 */
public final class GlowCopycatsCompat {
    private static final String ICCE = "com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity";
    private static final String IMSCE = "com.copycatsplus.copycats.foundation.copycat.multistate.IMultiStateCopycatBlockEntity";
    private static final String IMSB = "com.copycatsplus.copycats.foundation.copycat.multistate.IMultiStateCopycatBlock";
    private static final String STORAGE = "com.copycatsplus.copycats.foundation.copycat.multistate.MaterialItemStorage";
    private static final String ITEM = "com.copycatsplus.copycats.foundation.copycat.multistate.MaterialItemStorage$MaterialItem";

    private GlowCopycatsCompat() {
    }

    public static boolean isCopycat(Level level, BlockPos pos) {
        if (!ModList.get().isLoaded("copycats")) {
            return false;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) {
            return false;
        }
        try {
            return Class.forName(ICCE).isInstance(be);
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    public static boolean tryDye(Level level, BlockPos pos, BlockState state,
                                 BlockHitResult hit, int color) {
        return trySetColor(level, pos, state, hit, color);
    }

    public static boolean trySetColor(Level level, BlockPos pos, BlockState state,
                                      BlockHitResult hit, int color) {
        if (!ModList.get().isLoaded("copycats")) {
            return false;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) {
            return false;
        }
        try {
            Class<?> copytEntity = Class.forName(ICCE);
            if (!copytEntity.isInstance(be)) {
                return false;
            }
            Class<?> multiEntityType = Class.forName(IMSCE);
            Class<?> multiBlockType = Class.forName(IMSB);
            if (multiEntityType.isInstance(be) && multiBlockType.isInstance(state.getBlock())) {
                Method propertyMethod = multiBlockType.getMethod("getPropertyFromInteraction",
                        BlockState.class, net.minecraft.world.level.BlockGetter.class,
                        BlockPos.class, BlockHitResult.class, boolean.class);
                String property = (String) propertyMethod.invoke(state.getBlock(), state, level, pos, hit, false);
                if (property == null) {
                    return false;
                }
                Method partExists = multiBlockType.getMethod("partExists", BlockState.class, String.class);
                if (!Boolean.TRUE.equals(partExists.invoke(state.getBlock(), state, property))) {
                    return false;
                }
                Object storage = multiEntityType.getMethod("getMaterialItemStorage").invoke(be);
                Object item = Class.forName(STORAGE).getMethod("getMaterialItem", String.class)
                        .invoke(storage, property);
                if (item == null) {
                    return false;
                }
                BlockState material = (BlockState) Class.forName(ITEM).getMethod("material").invoke(item);
                if (!GlowColors.isGlow(material) || !material.hasProperty(GlowColors.COLOR)) {
                    return false;
                }
                if (!level.isClientSide) {
                    multiEntityType.getMethod("setMaterial", String.class, BlockState.class)
                            .invoke(be, property, GlowColors.withColor(material, color));
                }
                return true;
            }

            BlockState material = (BlockState) copytEntity.getMethod("getMaterial").invoke(be);
            if (!GlowColors.isGlow(material) || !material.hasProperty(GlowColors.COLOR)) {
                return false;
            }
            if (!level.isClientSide) {
                copytEntity.getMethod("setMaterial", BlockState.class)
                        .invoke(be, GlowColors.withColor(material, color));
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }
}
