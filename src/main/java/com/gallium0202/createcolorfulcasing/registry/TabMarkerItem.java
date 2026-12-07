package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.world.item.Item;

/** 创造栏占位物品：不可见、不可交互，只用于撑出行和定位横幅。 */
public class TabMarkerItem extends Item {
    public TabMarkerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public net.minecraft.network.chat.Component getName(net.minecraft.world.item.ItemStack stack) {
        return net.minecraft.network.chat.Component.empty();
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack,
                                net.minecraft.world.item.Item.TooltipContext context,
                                java.util.List<net.minecraft.network.chat.Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
    }
}
