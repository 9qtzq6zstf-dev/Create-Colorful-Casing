package com.gallium0202.createcolorfulcasing.compat.jade;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.compat.patina.PatinaWeatheringText;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.gallium0202.createcolorfulcasing.registry.EncasingVariants;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

enum PipeWeatheringProvider implements IBlockComponentProvider {
    INSTANCE;

    @Override
    public ResourceLocation getUid() {
        return ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "pipe_weathering");
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        var variant = EncasingVariants.get(accessor.getBlockState().getBlock());
        if (variant == null || !variant.pipe()) {
            return;
        }
        // 分别读取真实来源，不能用包壳方块继承的 Patina 接口推断内部状态。
        PatinaWeatheringText.state(variant.source()).ifPresent(state ->
                tooltip.add(Component.translatable("jade.createpatina.pipe_state", state)));
        PatinaWeatheringText.state(DynamicCasings.source(variant.glass())).ifPresent(state ->
                tooltip.add(Component.translatable("jade.createpatina.casing_state", state)));
    }
}
