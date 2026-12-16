package com.gallium0202.createcolorfulcasing.client;

import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import static com.gallium0202.createcolorfulcasing.client.GeneratedAssets.put;

/** 动力包壳方块的模型和状态资源，不改变其 BE/Flywheel 策略。 */
final class KineticAssetGenerator {
    private KineticAssetGenerator() {
    }

    static void generate(Map<ResourceLocation, byte[]> map) {
        for (com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Variant variant
                : com.gallium0202.createcolorfulcasing.registry.EncasedVariants.all()) {
            String name = variant.path();
            if (!DynamicCasings.isActive(variant.glass())) {
                put(map, "blockstates/" + name + ".json",
                        "{\n  \"variants\": {\"\": {\"model\": \"minecraft:block/air\"}}\n}\n");
                continue;
            }
            Block source = DynamicCasings.source(variant.glass());
            var style = DynamicCasings.style(variant.glass());
            String casing = CasingSprites.plain(source, CasingFaces.resolve(source).group(
                    net.minecraft.core.Direction.UP), style).toString();
            String opening = EncasedTextures.gearbox(source).toString();
            String side = (variant.kind()
                    == com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Kind.LARGE_COGWHEEL
                            ? CasingSprites.encasedSideConnected(source)
                            : CasingSprites.encasedSide(source)).toString();
            String ns = CreateColorfulCasing.MODID;
            switch (variant.kind()) {
                case SHAFT -> {
                    put(map, "blockstates/" + name + ".json",
                            "{\n  \"variants\": {\n"
                                    + "    \"axis=x\": {\"model\": \"" + ns + ":block/" + name
                                    + "\", \"x\": 90, \"y\": 90, \"uvlock\": true},\n"
                                    + "    \"axis=y\": {\"model\": \"" + ns + ":block/" + name
                                    + "\", \"uvlock\": true},\n"
                                    + "    \"axis=z\": {\"model\": \"" + ns + ":block/" + name
                                    + "\", \"x\": 90, \"y\": 180, \"uvlock\": true}\n  }\n}\n");
                    put(map, "models/block/" + name + ".json",
                            EncasedModels.build("create_colorful_casing:block/encased_shaft/block",
                                    casing, opening, null, style.renderType()));
                }
                case COGWHEEL, LARGE_COGWHEEL -> {
                    String base = variant.kind()
                            == com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Kind.COGWHEEL
                                    ? "encased_cogwheel/" : "encased_large_cogwheel/";
                    String[] parts = {"block", "block_top", "block_bottom", "block_top_bottom"};
                    String[] suffixes = {"", "_top", "_bottom", "_top_bottom"};
                    for (int i = 0; i < parts.length; i++) {
                        put(map, "models/block/" + name + suffixes[i] + ".json",
                                EncasedModels.build("create_colorful_casing:block/" + base + parts[i], casing,
                                        opening, side, style.renderType()));
                    }
                    StringBuilder bs = new StringBuilder("{\n  \"variants\": {\n");
                    String[] axes = {"x", "y", "z"};
                    boolean first = true;
                    for (String axis : axes) {
                        for (int top = 0; top < 2; top++) {
                            for (int bottom = 0; bottom < 2; bottom++) {
                                if (!first) {
                                    bs.append(",\n");
                                }
                                first = false;
                                String suffix = top == 0
                                        ? (bottom == 0 ? "" : "_bottom")
                                        : (bottom == 0 ? "_top" : "_top_bottom");
                                bs.append("    \"axis=").append(axis)
                                        .append(",bottom_shaft=").append(bottom != 0)
                                        .append(",top_shaft=").append(top != 0)
                                        .append("\": {\"model\": \"").append(ns).append(":block/")
                                        .append(name).append(suffix).append("\"");
                                if (axis.equals("x")) {
                                    bs.append(", \"x\": 90, \"y\": 90");
                                } else if (axis.equals("z")) {
                                    bs.append(", \"x\": 90, \"y\": 180");
                                }
                                bs.append("}");
                            }
                        }
                    }
                    bs.append("\n  }\n}\n");
                    put(map, "blockstates/" + name + ".json", bs.toString());
                }
            }
        }
    }
}
