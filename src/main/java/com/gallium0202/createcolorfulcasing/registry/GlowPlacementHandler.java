package com.gallium0202.createcolorfulcasing.registry;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.simibubi.create.content.decoration.copycat.CopycatBlock;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** 副手染料辅助放置：普通放置/包壳立即染色；Copycat 材质写入后补色。 */
public final class GlowPlacementHandler {
    private static final List<Pending> PENDING = new ArrayList<>();

    private GlowPlacementHandler() {
    }

    /** 普通方块放置完成时立即补色，不再走 tick 延迟。 */
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.isCanceled()
                || !(event.getLevel() instanceof Level level)) {
            return;
        }
        BlockState placed = event.getPlacedBlock();
        GlowColors.applyOffhandDye(level, event.getPos(), placed, player);
    }

    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof Player player)
                || !(event.getItemStack().getItem() instanceof BlockItem blockItem)
                || !(player.getOffhandItem().getItem() instanceof DyeItem dye)
                || event.getFace() == null
                || event.getLevel().isClientSide) {
            return;
        }
        BlockState itemState = blockItem.getBlock().defaultBlockState();
        if (!GlowColors.isGlow(itemState)) {
            return;
        }
        Level level = event.getLevel();
        BlockState clicked = level.getBlockState(event.getPos());
        if (!(clicked.getBlock() instanceof CopycatBlock)
                && !GlowCopycatsCompat.isCopycat(level, event.getPos())) {
            return;
        }
        int color = GlowColors.dyeValue(dye.getDyeColor());
        PENDING.add(new Pending(level, event.getPos(), event.getHitVec(), color));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        Iterator<Pending> iterator = PENDING.iterator();
        while (iterator.hasNext()) {
            Pending pending = iterator.next();
            if (--pending.ticks > 0) {
                continue;
            }
            iterator.remove();
            pending.apply();
        }
    }

    private static final class Pending {
        private final Level level;
        private final BlockPos clickedPos;
        private final BlockHitResult hit;
        private final int color;
        private int ticks = 1;

        private Pending(Level level, BlockPos clickedPos, BlockHitResult hit, int color) {
            this.level = level;
            this.clickedPos = clickedPos;
            this.hit = hit;
            this.color = color;
        }

        private void apply() {
            BlockState clicked = level.getBlockState(clickedPos);
            if (clicked.getBlock() instanceof CopycatBlock
                    && level.getBlockEntity(clickedPos) instanceof CopycatBlockEntity copycat) {
                BlockState material = copycat.getMaterial();
                if (GlowColors.isGlow(material) && material.hasProperty(GlowColors.COLOR)) {
                    copycat.setMaterial(GlowColors.withColor(material, color));
                }
                return;
            }
            GlowCopycatsCompat.trySetColor(level, clickedPos, clicked, hit, color);
        }
    }
}
