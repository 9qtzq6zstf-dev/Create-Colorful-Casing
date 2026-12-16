package com.gallium0202.createcolorfulcasing.client;

import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import static com.gallium0202.createcolorfulcasing.client.GeneratedAssets.put;

/** 普通玻璃机壳的 blockstate、方块及物品模型。 */
final class CasingAssetGenerator {
    private CasingAssetGenerator() {
    }

    static void generate(Map<ResourceLocation, byte[]> map) {
        for (Block glass : DynamicCasings.SOURCE_IDS.keySet()) {
            String name = BuiltInRegistries.BLOCK.getKey(glass).getPath();
            if (!DynamicCasings.isActive(glass)) {
                put(map, "blockstates/" + name + ".json",
                        "{\n  \"variants\": {\"\": {\"model\": \"minecraft:block/air\"}}\n}\n");
                put(map, "models/item/" + name + ".json",
                        "{\n  \"parent\": \"minecraft:block/air\"\n}\n");
                CreateColorfulCasing.LOGGER.warn("[DynamicCasings] 跳过机壳 {}（源方块不存在或已隐藏）",
                        DynamicCasings.sourceId(glass));
                continue;
            }
            Block source = DynamicCasings.source(glass);
            var style = DynamicCasings.style(glass);

            put(map, "blockstates/" + name + ".json",
                    "{\n  \"variants\": {\"\": {\"model\": \""
                            + CreateColorfulCasing.MODID + ":block/" + name + "\"}}\n}\n");
            CasingFaces faces = CasingFaces.resolve(source);
            StringBuilder tex = new StringBuilder();
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                if (tex.length() > 0) {
                    tex.append(",\n");
                }
                String label = faces.group(dir);
                tex.append("    \"").append(dir.getName()).append("\": \"")
                        .append(CasingSprites.plain(source, label, style)).append("\"");
            }
            tex.append(",\n    \"particle\": \"")
                    .append(CasingSprites.plain(source, faces.particleLabel, style)).append("\"");
            put(map, "models/block/" + name + ".json",
                    "{\n  \"parent\": \"minecraft:block/cube\",\n"
                            + "  \"render_type\": \"" + style.renderType() + "\",\n"
                            + "  \"textures\": {\n" + tex + "\n  }\n}\n");

            put(map, "models/item/" + name + ".json",
                    "{\n  \"parent\": \"" + CreateColorfulCasing.MODID + ":block/" + name + "\"\n}\n");

        }
    }
}
