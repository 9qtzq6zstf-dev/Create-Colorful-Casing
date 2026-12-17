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
        return build(parentModel, casing, opening, side, "minecraft:cutout_mipped");
    }

    public static String build(String parentModel, String casing, String opening, String side,
                               String renderType) {
        return build(parentModel, casing, opening, side, renderType, false);
    }

    public static String build(String parentModel, String casing, String opening, String side,
                               String renderType, boolean disableAmbientOcclusion) {
        JsonObject out = new JsonObject();
        out.addProperty("parent", parentModel);
        if (disableAmbientOcclusion) {
            out.addProperty("ambientocclusion", false);
        }
        out.addProperty("render_type", renderType);
        JsonObject textures = new JsonObject();
        textures.addProperty("casing", casing);
        textures.addProperty("particle", casing);
        textures.addProperty("opening", opening);
        textures.addProperty("1", opening);
        textures.addProperty("4", opening);
        textures.addProperty("2", "minecraft:block/stripped_spruce_log_top");
        textures.addProperty("3", "minecraft:block/stripped_spruce_log_top");
        if (side != null) {
            textures.addProperty("side", side);
        }
        out.add("textures", textures);
        return out.toString();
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
