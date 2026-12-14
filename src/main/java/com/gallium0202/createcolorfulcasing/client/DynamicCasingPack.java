package com.gallium0202.createcolorfulcasing.client;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** 客户端动态资源入口；按固定顺序调用生成器并注入内存资源包。 */
@OnlyIn(Dist.CLIENT)
public final class DynamicCasingPack {
    private static final String PACK_ID = "create_colorful_casing:dynamic";

    private DynamicCasingPack() {
    }

    public static void register(AddPackFindersEvent event) {
        PackType type = event.getPackType();
        if (type != PackType.CLIENT_RESOURCES) {
            return;
        }
        Map<ResourceLocation, byte[]> resources = buildAssets();
        if (resources.isEmpty()) {
            return;
        }

        int format = SharedConstants.getCurrentVersion().getPackVersion(type);
        byte[] meta = ("{\"pack\":{\"pack_format\":" + format
                + ",\"description\":\"Create: Colorful Casing generated resources\"}}")
                .getBytes(StandardCharsets.UTF_8);

        PackLocationInfo location = new PackLocationInfo(PACK_ID + "_" + (type == PackType.CLIENT_RESOURCES ? "assets" : "data"),
                Component.literal("Create: Colorful Casing (generated)"),
                PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo info) {
                return new GeneratedClientPack(info, resources, meta, format);
            }

            @Override
            public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                return new GeneratedClientPack(info, resources, meta, format);
            }
        };

        Pack pack = Pack.readMetaAndCreate(location, supplier, type,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack == null) {
            CreateColorfulCasing.LOGGER.error("[DynamicCasingPack] 创建资源包失败 ({})", type);
            return;
        }
        event.addRepositorySource(consumer -> consumer.accept(pack));
        CreateColorfulCasing.LOGGER.info("[DynamicCasingPack] 已注入 {} 个资源 ({})",
                resources.size(), type);
    }

    private static Map<ResourceLocation, byte[]> buildAssets() {
        Map<ResourceLocation, byte[]> map = new LinkedHashMap<>();
        CasingAssetGenerator.generate(map);
        PipeAssetGenerator.generate(map);
        KineticAssetGenerator.generate(map);
        LanguageAssetGenerator.generate(map, "en_us");
        LanguageAssetGenerator.generate(map, "zh_cn");
        return map;
    }
}
