package com.gallium0202.createcolorfulcasing.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 创造栏布局：按来源模组分组，每组先空出一整行画横幅。 */
@OnlyIn(Dist.CLIENT)
public final class CreativeTabLayout {
    public static final String GROUP_KEY = "group";
    public static final String BANNER_KEY = "banner";

    private CreativeTabLayout() {
    }

    public static void fill(CreativeModeTab.Output output) {
        Map<String, List<Block>> groups = new LinkedHashMap<>();
        for (Block glass : DynamicCasings.activeSources().keySet()) {
            ResourceLocation sourceId = DynamicCasings.sourceId(glass);
            if (sourceId == null) {
                continue;
            }
            groups.computeIfAbsent(sourceId.getNamespace(), k -> new ArrayList<>()).add(glass);
        }

        // 机械动力（create）永远排最上面，其余按命名空间排序
        java.util.List<String> order = new ArrayList<>(groups.keySet());
        order.sort((a, b) -> {
            if (a.equals("create")) {
                return -1;
            }
            if (b.equals("create")) {
                return 1;
            }
            return a.compareTo(b);
        });

        int index = 0;
        for (String namespace : order) {
            List<Block> blocks = groups.get(namespace);
            blocks.sort(java.util.Comparator
                    .comparing((Block block) -> DynamicCasings.sourceId(block).toString())
                    .thenComparingInt(block -> DynamicCasings.style(block).ordinal()));
            int padding = (9 - index % 9) % 9;
            for (int i = 0; i < padding; i++) {
                output.accept(marker(null, false, index), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                index++;
            }
            for (int i = 0; i < 9; i++) {
                output.accept(marker(namespace, true, index), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                index++;
            }
            String currentSource = null;
            for (Block glass : blocks) {
                String source = DynamicCasings.sourceId(glass).toString();
                if (!source.equals(currentSource)) {
                    // 每个同源机壳组单独起一行。
                    int sourcePadding = (9 - index % 9) % 9;
                    for (int i = 0; i < sourcePadding; i++) {
                        output.accept(marker(null, false, index), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                        index++;
                    }
                    // 强制在本模组页展示原机壳；有物品时放在组首。
                    Block sourceBlock = DynamicCasings.source(glass);
                    if (sourceBlock != null) {
                        ItemStack sourceStack = new ItemStack(sourceBlock);
                        if (!sourceStack.isEmpty()) {
                            output.accept(sourceStack);
                            index++;
                        }
                    }
                    currentSource = source;
                }
                output.accept(new ItemStack(glass));
                index++;
            }
        }
    }

    public static ItemStack marker(String namespace, boolean banner, int sequence) {
        ItemStack stack = new ItemStack(CreateColorfulCasing.TAB_MARKER.get());
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(BANNER_KEY, banner);
        tag.putInt("seq", sequence);
        if (namespace != null) {
            tag.putString(GROUP_KEY, namespace);
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.HIDE_TOOLTIP, Unit.INSTANCE);
        return stack;
    }

    public static boolean isMarker(ItemStack stack) {
        return !stack.isEmpty() && stack.is(CreateColorfulCasing.TAB_MARKER.get());
    }

    public static boolean isBanner(ItemStack stack) {
        if (!isMarker(stack)) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(BANNER_KEY);
    }

    public static String group(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(GROUP_KEY);
    }
}
