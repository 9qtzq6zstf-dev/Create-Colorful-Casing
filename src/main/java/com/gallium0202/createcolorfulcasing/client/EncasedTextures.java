package com.gallium0202.createcolorfulcasing.client;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

/** 从来源机壳自己的套壳模型里读取传动面（opening/4）贴图。 */
@OnlyIn(Dist.CLIENT)
public final class EncasedTextures {
    private static final ResourceLocation FALLBACK =
            ResourceLocation.fromNamespaceAndPath("create", "block/gearbox");

    private EncasedTextures() {
    }

    public static ResourceLocation gearbox(Block source) {
        Block encased = findEncased(source);

        if (encased != null) {
            String texture = textureFromBlock(encased, "4");
            if (texture == null) {
                texture = textureFromBlock(encased, "opening");
            }

            if (texture != null) {

                return texture.contains(":")
                        ? ResourceLocation.parse(texture)
                        : ResourceLocation.fromNamespaceAndPath(
                                BuiltInRegistries.BLOCK.getKey(encased).getNamespace(), texture);
            }
        }
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(source);
        if (key != null && key.getPath().contains("brass")) {
            return ResourceLocation.fromNamespaceAndPath("create", "block/brass_gearbox");
        }
        return FALLBACK;
    }

    /** 来源机壳套壳模型的侧面贴图（plain / connected）。 */
    public static ResourceLocation side(Block source, boolean connected) {
        Block encased = findEncased(source);
        if (encased == null) {
            return null;
        }
        String texture = textureFromBlock(encased, "side");
        if (texture == null) {
            return null;
        }
        if (texture.startsWith("#")) {
            return null;
        }
        ResourceLocation id = texture.contains(":")
                ? ResourceLocation.parse(texture)
                : ResourceLocation.fromNamespaceAndPath(
                        BuiltInRegistries.BLOCK.getKey(encased).getNamespace(), texture);
        String path = id.getPath();
        String plainPath = path.endsWith("_connected")
                ? path.substring(0, path.length() - "_connected".length()) : path;
        ResourceLocation plainId = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), plainPath);
        ResourceLocation connectedId = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), plainPath + "_connected");
        // 成对选择，避免普通面和连接面来自不同材质；缺任意一张则使用完整回退对。
        if (!textureExists(plainId) || !textureExists(connectedId)) {
            return null;
        }
        return connected ? connectedId : plainId;
    }

    private static boolean textureExists(ResourceLocation texture) {
        Path path = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.findResource(
                texture.getNamespace(), "assets/" + texture.getNamespace() + "/textures/" + texture.getPath() + ".png");
        return path != null && Files.isRegularFile(path);
    }

    private static Block findEncased(Block source) {
        // 首次资源加载与 common setup 可并行；禁止迭代会被初始化线程追加的 ArrayList。
        Object[] variants = EncasingRegistry.getVariants(AllBlocks.COGWHEEL.get()).toArray();
        for (Object value : variants) {
            if (!(value instanceof Block variant)) {
                continue;
            }
            if (variant instanceof EncasedBlock encased && encased.getCasing() == source) {
                return variant;
            }
        }
        return null;
    }

    private static String textureFromBlock(Block block, String key) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        String ns = id.getNamespace();
        String path = id.getPath();
        var json = readJson(ns, "blockstates/" + path + ".json");
        String model = modelId(json);

        if (model == null) {
            return null;
        }
        for (int depth = 0; depth < 10 && model != null; depth++) {
            var modelJson = readJson(model);

            if (modelJson == null) {
                return null;
            }
            if (modelJson.has("textures")) {
                var textures = modelJson.getAsJsonObject("textures");
                if (textures.has(key)) {
                    return textures.get(key).getAsString();
                }
            }
            if (!modelJson.has("parent")) {
                return null;
            }
            model = modelJson.get("parent").getAsString();
            if (!model.contains(":")) {
                model = "minecraft:" + model;
            }
        }
        return null;
    }

    private static String modelId(com.google.gson.JsonObject json) {
        if (json == null || !json.has("variants")) {
            return null;
        }
        for (var entry : json.getAsJsonObject("variants").entrySet()) {
            var value = entry.getValue();
            if (value.isJsonArray() && value.getAsJsonArray().size() > 0) {
                value = value.getAsJsonArray().get(0);
            }
            if (value.isJsonObject() && value.getAsJsonObject().has("model")) {
                return value.getAsJsonObject().get("model").getAsString();
            }
        }
        return null;
    }

    private static com.google.gson.JsonObject readJson(String namespace, String path) {
        byte[] bytes = readBytes(namespace, path);
        if (bytes == null) {
            return null;
        }
        try {
            return com.google.gson.JsonParser.parseString(
                    new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] readBytes(String namespace, String path) {
        String full = "assets/" + namespace + "/" + path;
        for (var info : ModList.get().getModFiles()) {
            try {
                Path root = info.getFile().getFilePath();
                if (java.nio.file.Files.isDirectory(root)) {
                    Path file = root.resolve(full);
                    if (java.nio.file.Files.isRegularFile(file)) {
                        return java.nio.file.Files.readAllBytes(file);
                    }
                } else {
                    try (var zip = new java.util.zip.ZipFile(root.toFile())) {
                        var entry = zip.getEntry(full);
                        if (entry != null) {
                            try (var in = zip.getInputStream(entry)) {
                                return in.readAllBytes();
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
                // 继续下一个 mod
            }
        }
        return null;
    }

    private static com.google.gson.JsonObject readJson(String modelId) {
        String ns = modelId.contains(":") ? modelId.substring(0, modelId.indexOf(':')) : "minecraft";
        String path = modelId.contains(":") ? modelId.substring(modelId.indexOf(':') + 1) : modelId;
        return readJson(ns, "models/" + path + ".json");
    }

}
