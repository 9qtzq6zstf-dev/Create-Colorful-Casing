package com.gallium0202.createcolorfulcasing.client;

import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import static com.gallium0202.createcolorfulcasing.client.GeneratedAssets.put;

/** 仅生成玻璃外壳；内部裸管仍由 VisiblePipeModel 叠加。 */
final class PipeAssetGenerator {
    private PipeAssetGenerator() {
    }

    static void generate(Map<ResourceLocation, byte[]> map) {
        for (var variant : com.gallium0202.createcolorfulcasing.registry.EncasingVariants.all()) {
            if (!variant.pipe()) {
                continue;
            }
            Block source = DynamicCasings.source(variant.glass());
            var style = DynamicCasings.style(variant.glass());
            String flat = CasingSprites.plain(source, CasingFaces.resolve(source).group(
                    net.minecraft.core.Direction.UP), style).toString();
            String name = variant.path();
            String renderType = style.translucent() ? "minecraft:translucent" : "minecraft:cutout";
            put(map, "models/block/" + name + "_flat.json",
                    "{\"parent\":\"create:block/encased_fluid_pipe/block_flat\","
                            + "\"render_type\":\"" + renderType + "\",\"textures\":{\"0\":\"" + flat
                            + "\",\"particle\":\"" + flat + "\"}}");
            put(map, "models/block/" + name + "_open.json", pipeOpeningFrame(flat, renderType));
            boolean window = variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.GLASS_PIPE;
            put(map, "blockstates/" + name + ".json", window
                    ? windowBlockstate(CreateColorfulCasing.MODID, name) : pipeBlockstate(CreateColorfulCasing.MODID, name));
            String parent = window ? "create:block/fluid_pipe/window" : CreateColorfulCasing.MODID + ":block/" + name + "_flat";
            put(map, "models/item/" + name + ".json", "{\"parent\":\"" + parent + "\"}");
        }
    }

    static String pipeBlockstate(String ns, String name) {
        String[][] panels = {
                {"down", "x", "-90"}, {"up", "x", "90"}, {"north", "y", "180"},
                {"south", "y", "0"}, {"west", "y", "90"}, {"east", "y", "270"}};
        StringBuilder sb = new StringBuilder("{\n  \"multipart\": [\n");
        boolean first = true;
        for (String[] panel : panels) {
            // 开口边框在 VisiblePipeModel 中按实际连接情况过滤。
            for (String state : new String[]{"false", "true"}) {
                if (!first) {
                    sb.append(",\n");
                }
                first = false;
                sb.append("    {\"apply\": {\"model\": \"").append(ns).append(":block/")
                        .append(name).append(state.equals("false") ? "_flat" : "_open").append("\"");
                if (!panel[2].equals("0")) {
                    sb.append(", \"").append(panel[1]).append("\": ").append(panel[2]);
                }
                sb.append("}, \"when\": {\"").append(panel[0]).append("\": \"")
                        .append(state).append("\"}}");
            }
        }
        // 内部管道及附件由 VisiblePipeModel 使用原版裸管模型完整渲染。
        sb.append("\n  ]\n}\n");
        return sb.toString();
    }

    static String windowBlockstate(String ns, String name) {
        StringBuilder sb = new StringBuilder("{\n  \"multipart\": [\n");
        boolean first = true;
        String[] axes = {"x", "y", "z"};
        for (String axis : axes) {
            String[] flats;
            if (axis.equals("y")) {
                flats = new String[]{"north|y|180", "south|y|0", "west|y|90", "east|y|270"};
            } else if (axis.equals("x")) {
                flats = new String[]{"down|x|-90", "up|x|90", "north|y|180", "south|y|0"};
            } else {
                flats = new String[]{"down|x|-90", "up|x|90", "west|y|90", "east|y|270"};
            }
            for (String flat : flats) {
                first = appendWindowEntry(sb, first, ns, name + "_flat", axis, flat);
            }
            String[] ends = switch (axis) {
                case "x" -> new String[]{"west|y|90", "east|y|270"};
                case "y" -> new String[]{"down|x|-90", "up|x|90"};
                default -> new String[]{"north|y|180", "south|y|0"};
            };
            for (String end : ends) {
                first = appendWindowEntry(sb, first, ns, name + "_open", axis, end);
            }
        }
        sb.append("\n  ]\n}\n");
        return sb.toString();
    }

    /** 仅挖去原版端环占用的 [3,13] 区域，其余像素与完整玻璃机壳相同。 */
    static String pipeOpeningFrame(String texture, String renderType) {
        com.google.gson.JsonObject model = new com.google.gson.JsonObject();
        model.addProperty("ambientocclusion", false);
        model.addProperty("render_type", renderType);
        com.google.gson.JsonObject textures = new com.google.gson.JsonObject();
        textures.addProperty("frame", texture);
        textures.addProperty("particle", texture);
        model.add("textures", textures);
        com.google.gson.JsonArray elements = new com.google.gson.JsonArray();
        for (int[] rect : new int[][]{{0, 0, 3, 16}, {13, 0, 16, 16},
                {3, 0, 13, 3}, {3, 13, 13, 16}}) {
            String element = "{\"from\":[" + rect[0] + "," + rect[1] + ",16],\"to\":["
                    + rect[2] + "," + rect[3] + ",16],\"faces\":{\"south\":{\"texture\":\"#frame\","
                    + "\"uv\":[" + rect[0] + "," + (16 - rect[3]) + "," + rect[2] + ","
                    + (16 - rect[1]) + "]}}}";
            elements.add(com.google.gson.JsonParser.parseString(element));
        }
        model.add("elements", elements);
        return model.toString();
    }

    private static boolean appendWindowEntry(StringBuilder sb, boolean first, String ns,
                                             String model, String axis, String spec) {
        if (!first) {
            sb.append(",\n");
        }
        first = false;
        String[] parts = spec.split("\\|");
        sb.append("    {\"apply\": {\"model\": \"").append(ns).append(":block/")
                .append(model).append("\"");
        if (!parts[2].equals("0")) {
            sb.append(", \"").append(parts[1]).append("\": ").append(parts[2]);
        }
        sb.append("}, \"when\": {\"axis\": \"").append(axis).append("\"}}");
        return false;
    }
}
