package com.gallium0202.createcolorfulcasing.client;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 读取用户提供的套壳模型（已剔除内面），替换贴图并设为 cutout。 */
@OnlyIn(Dist.CLIENT)
public final class EncasedModels {
    private EncasedModels() {
    }

    public static String build(String parentModel, String casing, String opening, String side) {
        JsonObject out = new JsonObject();
        out.addProperty("parent", parentModel);
        out.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("casing", casing);
        textures.addProperty("particle", casing);
        textures.addProperty("opening", opening);
        textures.addProperty("1", opening);
        textures.addProperty("4", opening);
        if (side != null) {
            textures.addProperty("side", side);
        }
        out.add("textures", textures);
        return out.toString();
    }

    /** 轴：按 top/bottom 删除顶部/底部边框与内部水平面。 */
    public static String buildShaft(String casing, String opening, boolean top, boolean bottom) {
        JsonObject base = readModel("create_colorful_casing:block/encased_shaft/block");
        JsonObject out = base == null ? new JsonObject() : base.deepCopy();
        out.addProperty("parent", "block/block");
        out.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("casing", casing);
        textures.addProperty("particle", casing);
        textures.addProperty("opening", opening);
        textures.addProperty("1", opening);
        out.add("textures", textures);

        if (base != null && base.has("elements")) {
            com.google.gson.JsonArray elements = new com.google.gson.JsonArray();
            for (var element : base.getAsJsonArray("elements")) {
                JsonObject copy = stripShaftFaces(element.getAsJsonObject(), top, bottom);
                if (copy == null) {
                    continue;
                }
                elements.add(copy);
            }
            out.add("elements", elements);
        }
        return out.toString();
    }

    private static JsonObject stripShaftFaces(JsonObject element, boolean top, boolean bottom) {
        JsonObject copy = element.deepCopy();
        com.google.gson.JsonArray from = copy.getAsJsonArray("from");
        com.google.gson.JsonArray to = copy.getAsJsonArray("to");
        if (from == null || to == null) {
            return copy;
        }
        double minY = from.get(1).getAsDouble();
        double maxY = to.get(1).getAsDouble();
        if (top && minY >= 15) {
            return null;
        }
        if (bottom && maxY <= 1) {
            return null;
        }
        JsonObject faces = copy.getAsJsonObject("faces");
        if (faces != null) {
            if (top && (Math.abs(maxY - 15) < 0.01 || Math.abs(maxY - 16) < 0.01)) {
                faces.remove("up");
            }
            if (bottom && (Math.abs(minY - 1) < 0.01 || Math.abs(minY) < 0.01)) {
                faces.remove("down");
            }
        }
        return copy;
    }

    private static JsonObject readModel(String modelId) {
        String ns = modelId.contains(":") ? modelId.substring(0, modelId.indexOf(':'))
                : "create_colorful_casing";
        String path = modelId.contains(":") ? modelId.substring(modelId.indexOf(':') + 1) : modelId;
        String resource = "/assets/" + ns + "/models/" + path + ".json";
        try (InputStream in = EncasedModels.class.getResourceAsStream(resource)) {
            if (in == null) {
                return null;
            }
            return com.google.gson.JsonParser.parseString(
                    new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }
}
