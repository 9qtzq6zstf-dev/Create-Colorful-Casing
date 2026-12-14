package com.gallium0202.createcolorfulcasing.client;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import static com.gallium0202.createcolorfulcasing.client.GeneratedAssets.put;

/** 合并静态语言、来源管道名称及来源模组创造栏标题。 */
final class LanguageAssetGenerator {
    private LanguageAssetGenerator() {
    }

    static void generate(Map<ResourceLocation, byte[]> map, String lang) {
        com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
        try (var in = LanguageAssetGenerator.class.getResourceAsStream(
                "/assets/create_colorful_casing/lang/" + lang + ".json")) {
            if (in != null) {
                obj = com.google.gson.JsonParser.parseString(
                        new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (Exception ignored) {
            // 静态语言缺失时用空对象
        }
        for (var variant : com.gallium0202.createcolorfulcasing.registry.EncasingVariants.all()) {
            ResourceLocation sourceId = DynamicCasings.sourceId(variant.glass());
            Block source = DynamicCasings.source(variant.glass());
            String sourceName = sourceId == null ? variant.path() : sourceId.toString();
            if (sourceId != null && source != null) {
                var sourceLang = DynamicCasings.readJson(sourceId.getNamespace(), "lang/" + lang + ".json");
                if (sourceLang != null && sourceLang.has(source.getDescriptionId())) {
                    sourceName = sourceLang.get(source.getDescriptionId()).getAsString();
                }
            }
            boolean chinese = "zh_cn".equals(lang);
            String glassName = chinese
                    ? (sourceName.contains("机壳") ? sourceName.replace("机壳", "玻璃机壳") : "玻璃" + sourceName)
                    : (sourceName.contains("Casing") ? sourceName.replace("Casing", "Glass Casing") : "Glass " + sourceName);
            if (!variant.pipe()) {
                String material = chinese
                        ? (glassName.endsWith("机壳") ? glassName.substring(0, glassName.length() - 2) : glassName)
                        : (glassName.endsWith(" Casing") ? glassName.substring(0, glassName.length() - 7) : glassName);
                String component = chinese ? switch (variant.kind()) {
                    case SHAFT -> "传动杆箱";
                    case LARGE_COGWHEEL -> "大齿轮箱";
                    default -> "齿轮箱";
                } : localizedBlockName(variant.source(), lang, switch (variant.kind()) {
                    case SHAFT -> "Shaft";
                    case LARGE_COGWHEEL -> "Large Cogwheel";
                    default -> "Cogwheel";
                });
                obj.addProperty(variant.block().getDescriptionId(), chinese
                        ? material + component : material + " Encased " + component);
                continue;
            }
            boolean window = variant.kind()
                    == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.GLASS_PIPE;
            String pipeName = localizedBlockName(variant.source(), lang,
                    chinese ? (window ? "玻璃流体管道" : "流体管道")
                            : (window ? "Glass Fluid Pipe" : "Fluid Pipe"));
            obj.addProperty(variant.block().getDescriptionId(), chinese
                    ? glassName + "包裹的" + pipeName
                    : glassName + " Encased " + pipeName);
        }
        for (Block glass : DynamicCasings.SOURCE_IDS.keySet()) {
            ResourceLocation sourceId = DynamicCasings.sourceId(glass);
            if (sourceId == null) {
                continue;
            }
            String namespace = sourceId.getNamespace();
            obj.addProperty("item.create_colorful_casing.tab_label." + namespace,
                    displayName(namespace));
        }
        put(map, "lang/" + lang + ".json", obj.toString());
    }

    private static String displayName(String namespace) {
        return net.neoforged.fml.ModList.get().getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(namespace);
    }

    private static String localizedBlockName(Block block, String lang, String fallback) {
        var id = BuiltInRegistries.BLOCK.getKey(block);
        var translations = DynamicCasings.readJson(id.getNamespace(), "lang/" + lang + ".json");
        if (translations != null && translations.has(block.getDescriptionId())) {
            return translations.get(block.getDescriptionId()).getAsString();
        }
        return fallback;
    }
}
