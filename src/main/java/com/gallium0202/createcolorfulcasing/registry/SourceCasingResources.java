package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModFileInfo;

/** 读取来源模组文件中的静态资源；不缓存结果，不改用客户端资源包视图。 */
final class SourceCasingResources {
    private SourceCasingResources() {
    }

    /** 机壳贴图是否完全不透明：按 blockstate -> model 链找主贴图。 */
    static boolean textureOpaque(ResourceLocation blockId) {
        try {
            return textureOpaqueUnsafe(blockId);
        } catch (Exception e) {
            return true;
        }
    }

    private static boolean textureOpaqueUnsafe(ResourceLocation blockId) {
        String texture = primaryTexture(blockId);
        ResourceLocation tex;
        if (texture == null) {
            tex = ResourceLocation.fromNamespaceAndPath(blockId.getNamespace(),
                    "block/" + blockId.getPath());
        } else if (texture.contains(":")) {
            tex = ResourceLocation.parse(texture);
        } else {
            tex = ResourceLocation.fromNamespaceAndPath(blockId.getNamespace(), texture);
        }
        java.nio.file.Path png = findResource(tex.getNamespace(),
                "assets/" + tex.getNamespace() + "/textures/" + tex.getPath() + ".png");
        if (png == null) {
            return true;
        }
        try (var in = java.nio.file.Files.newInputStream(png)) {
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(in);
            if (image == null) {
                return true;
            }
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if ((image.getRGB(x, y) >>> 24) != 255) {
                        return false;
                    }
                }
            }
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    /** 取模型里最有代表性的贴图（all/side/end/up...）。 */
    static String primaryTexture(ResourceLocation blockId) {
        com.google.gson.JsonObject blockstate = readJson(blockId.getNamespace(),
                "blockstates/" + blockId.getPath() + ".json");
        String model = modelFromBlockstate(blockstate);
        if (model == null) {
            return null;
        }
        java.util.Map<String, String> textures = new java.util.LinkedHashMap<>();
        String current = model;
        for (int depth = 0; depth < 10 && current != null; depth++) {
            com.google.gson.JsonObject json = readModel(current);
            if (json == null) {
                break;
            }
            if (json.has("textures")) {
                for (var e : json.getAsJsonObject("textures").entrySet()) {
                    textures.putIfAbsent(e.getKey(), e.getValue().getAsString());
                }
            }
            current = json.has("parent") ? json.get("parent").getAsString() : null;
        }
        for (String key : new String[]{"all", "side", "end", "up", "down", "particle"}) {
            String value = textures.get(key);
            if (value != null && !value.startsWith("#")) {
                return value;
            }
        }
        for (String value : textures.values()) {
            if (!value.startsWith("#")) {
                return value;
            }
        }
        return null;
    }

    static String modelFromBlockstate(com.google.gson.JsonObject json) {
        if (json == null) {
            return null;
        }
        try {
            if (json.has("variants") && json.get("variants").isJsonObject()) {
                for (var e : json.getAsJsonObject("variants").entrySet()) {
                    String model = modelFromVariant(e.getValue());
                    if (model != null) {
                        return model;
                    }
                }
            }
            if (json.has("multipart") && json.get("multipart").isJsonArray()) {
                for (var part : json.getAsJsonArray("multipart")) {
                    if (!part.isJsonObject()) {
                        continue;
                    }
                    var obj = part.getAsJsonObject();
                    if (obj.has("apply")) {
                        String model = modelFromVariant(obj.get("apply"));
                        if (model != null) {
                            return model;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private static String modelFromVariant(com.google.gson.JsonElement value) {
        if (value == null) {
            return null;
        }
        if (value.isJsonArray()) {
            for (var element : value.getAsJsonArray()) {
                String model = modelFromVariant(element);
                if (model != null) {
                    return model;
                }
            }
            return null;
        }
        if (value.isJsonObject() && value.getAsJsonObject().has("model")) {
            return value.getAsJsonObject().get("model").getAsString();
        }
        return null;
    }

    private static com.google.gson.JsonObject readModel(String modelId) {
        String ns = modelId.contains(":") ? modelId.substring(0, modelId.indexOf(':')) : "minecraft";
        String path = modelId.contains(":") ? modelId.substring(modelId.indexOf(':') + 1) : modelId;
        return readJson(ns, "models/" + path + ".json");
    }

    static com.google.gson.JsonObject readJson(String namespace, String path) {
        java.nio.file.Path file = findResource(namespace, "assets/" + namespace + "/" + path);
        if (file == null) {
            return null;
        }
        try (var in = java.nio.file.Files.newInputStream(file)) {
            return com.google.gson.JsonParser.parseString(
                    new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    static java.nio.file.Path findResource(String namespace, String path) {
        try {
            IModFileInfo info = ModList.get().getModFileById(namespace);
            if (info == null) {
                return null;
            }
            return info.getFile().findResource(path);
        } catch (Exception e) {
            return null;
        }
    }
}
