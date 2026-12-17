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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** 副手染料辅助放置：直接放置辉光方块或给伪装方块放入辉光材料时自动带上颜色。 */
public final class GlowPlacementHandler {
    private static final List<Pending> PENDING = new ArrayList<>();

    private GlowPlacementHandler() {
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
        int color = GlowColors.dyeValue(dye.getDyeColor());
        BlockPos placedPos = event.getPos().relative(event.getFace());
        PENDING.add(new Pending(event.getLevel(), event.getPos(), placedPos,
                event.getLevel().getBlockState(placedPos), event.getHitVec(), color));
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
        private final BlockPos placedPos;
        private final BlockState beforePlaced;
        private final BlockHitResult hit;
        private final int color;
        private int ticks = 2;

        private Pending(Level level, BlockPos clickedPos, BlockPos placedPos,
                        BlockState beforePlaced, BlockHitResult hit, int color) {
            this.level = level;
            this.clickedPos = clickedPos;
            this.placedPos = placedPos;
            this.beforePlaced = beforePlaced;
            this.hit = hit;
            this.color = color;
        }

        private void apply() {
            BlockState placed = level.getBlockState(placedPos);
            if (GlowColors.isGlow(placed) && placed.hasProperty(GlowColors.COLOR)
                    && !placed.equals(beforePlaced)) {
                level.setBlockAndUpdate(placedPos, GlowColors.withColor(placed, color));
            }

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
