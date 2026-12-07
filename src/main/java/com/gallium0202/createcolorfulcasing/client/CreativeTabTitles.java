package com.gallium0202.createcolorfulcasing.client;

import java.util.ArrayList;
import java.util.List;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

/** 解析每个来源 mod 的横幅标题。 */
@OnlyIn(Dist.CLIENT)
public final class CreativeTabTitles {
    private CreativeTabTitles() {
    }

    public static Component titleFor(String namespace) {
        String override = BannerConfig.override(namespace);
        if (override != null) {
            return Component.translatable(override);
        }
        // 优先用该 mod 自己的创造页标题（本身是翻译键，跟随语言）
        List<ResourceLocation> tabs = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.CREATIVE_MODE_TAB.keySet()) {
            if (id.getNamespace().equals(namespace)) {
                tabs.add(id);
            }
        }
        tabs.sort((a, b) -> a.getPath().compareTo(b.getPath()));
        if (!tabs.isEmpty()) {
            Component title = BuiltInRegistries.CREATIVE_MODE_TAB.get(tabs.get(0)).getDisplayName();
            if (title != null) {
                return title;
            }
        }
        return Component.translatable("item.create_colorful_casing.tab_label." + namespace);
    }

    public static String displayName(String namespace) {
        return ModList.get().getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(namespace);
    }
}
