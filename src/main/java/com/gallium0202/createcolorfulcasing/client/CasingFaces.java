package com.gallium0202.createcolorfulcasing.client;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

/**
 * 解析机壳 blockstate/model，得到：
 * - 这个模型用了哪些贴图键（all / end / side / up / down / ...）
 * - 哪些面共用同一张贴图（组）
 *
 * 不解析父模型几何，只沿 parent 链合并 textures，足以覆盖 cube_all / cube_column / cube 等常见写法。
 */
@OnlyIn(Dist.CLIENT)
public final class CasingFaces {
    private static final Direction[] DIRS = Direction.values();
    private static final String[] LABEL_PRIORITY = {
            "all", "end", "side", "up", "down", "north", "south", "east", "west", "top", "bottom"
    };

    public final String modelId;
    public final Map<String, ResourceLocation> textures = new LinkedHashMap<>();
    public final Map<String, String> keyToLabel = new LinkedHashMap<>();
    public final Map<String, ResourceLocation> groups = new LinkedHashMap<>();
    public final Map<Direction, String> faceGroup = new EnumMap<>(Direction.class);
    /** 父模型指定的 particle 贴图所属组 */
    public String particleLabel = "all";

    private CasingFaces(String modelId) {
        this.modelId = modelId;
    }

    public String group(Direction dir) {
        return faceGroup.getOrDefault(dir, "all");
    }

    public List<String> labels() {
        return new ArrayList<>(groups.keySet());
    }

    public static CasingFaces resolve(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        String modelId = blockstateModel(id);
        if (modelId == null) {
            modelId = id.getNamespace() + ":block/" + id.getPath();
        }
        CasingFaces faces = new CasingFaces(modelId);

        // 沿 parent 链合并 textures（子模型优先）
        String current = modelId;
        Map<String, String> rawTextures = new LinkedHashMap<>();
        for (int depth = 0; depth < 10 && current != null; depth++) {
            JsonObject json = readModel(current);
            if (json == null) {
                break;
            }
            if (json.has("textures")) {
                for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("textures").entrySet()) {
                    String raw = e.getValue().getAsString();
                    rawTextures.putIfAbsent(e.getKey(), raw);
                }
            }
            current = json.has("parent") ? json.get("parent").getAsString() : null;
        }
        for (String key : rawTextures.keySet()) {
            String raw = rawTextures.get(key);
            Set<String> visited = new LinkedHashSet<>();
            while (raw != null && raw.startsWith("#") && visited.add(raw)) {
                raw = rawTextures.get(raw.substring(1));
            }
            ResourceLocation resolved = resolveTexture(id, raw);
            if (resolved != null) {
                faces.textures.put(key, resolved);
            }
        }
        if (faces.textures.isEmpty()) {
            faces.textures.put("all", ResourceLocation.fromNamespaceAndPath(
                    id.getNamespace(), "block/" + id.getPath()));
        }

        // 按贴图分组：同一张贴图的键归为一组
        Map<ResourceLocation, List<String>> byTexture = new LinkedHashMap<>();
        for (Map.Entry<String, ResourceLocation> e : faces.textures.entrySet()) {
            if ("particle".equals(e.getKey()) || e.getValue() == null) {
                continue;
            }
            byTexture.computeIfAbsent(e.getValue(), k -> new ArrayList<>()).add(e.getKey());
        }
        for (Map.Entry<ResourceLocation, List<String>> e : byTexture.entrySet()) {
            String label = chooseLabel(e.getValue());
            faces.groups.put(label, e.getKey());
            for (String key : e.getValue()) {
                faces.keyToLabel.put(key, label);
                faces.textures.put(key, e.getKey());
            }
        }

        // 面 -> 组
        for (Direction dir : DIRS) {
            String key = faceKey(faces.textures.keySet(), dir);
            if (key == null) {
                continue;
            }
            String label = faces.keyToLabel.getOrDefault(key, "all");
            faces.faceGroup.put(dir, label);
        }
        if (faces.groups.isEmpty()) {
            faces.groups.put("all", ResourceLocation.fromNamespaceAndPath(
                    id.getNamespace(), "block/" + id.getPath()));
            for (Direction dir : DIRS) {
                faces.faceGroup.put(dir, "all");
            }
        }
        // particle：优先用父模型钦定的贴图；没有就退回到朝上的面
        ResourceLocation particleTex = faces.textures.get("particle");
        if (particleTex == null) {
            faces.particleLabel = faces.faceGroup.getOrDefault(Direction.UP, "all");
        } else {
            String found = null;
            for (var entry : faces.groups.entrySet()) {
                if (entry.getValue().equals(particleTex)) {
                    found = entry.getKey();
                    break;
                }
            }
            if (found == null) {
                found = "particle";
                faces.groups.put(found, particleTex);
            }
            faces.keyToLabel.put("particle", found);
            faces.particleLabel = found;
        }
        return faces;
    }

    private static String chooseLabel(List<String> keys) {
        for (String want : LABEL_PRIORITY) {
            if (keys.contains(want)) {
                return want;
            }
        }
        return keys.get(0);
    }

    private static String faceKey(Set<String> keys, Direction dir) {
        String[] candidates = switch (dir.getAxis()) {
            case Y -> dir == Direction.UP
                    ? new String[]{"up", "top", "end", "all"}
                    : new String[]{"down", "bottom", "end", "all"};
            case X -> new String[]{dir == Direction.EAST ? "east" : "west", "side", "all"};
            case Z -> new String[]{dir == Direction.SOUTH ? "south" : "north", "side", "all"};
        };
        for (String key : candidates) {
            if (keys.contains(key)) {
                return key;
            }
        }
        return null;
    }

    private static ResourceLocation resolveTexture(ResourceLocation blockId, String raw) {
        if (raw == null || raw.isBlank() || raw.startsWith("#")) {
            return null;
        }
        if (raw.contains(":")) {
            return ResourceLocation.parse(raw);
        }
        return ResourceLocation.fromNamespaceAndPath(blockId.getNamespace(), raw);
    }

    // ---------------- 读取 mod 文件 ----------------

    private static String blockstateModel(ResourceLocation blockId) {
        JsonObject json = readJson(blockId.getNamespace(),
                "blockstates/" + blockId.getPath() + ".json");
        if (json == null) {
            return null;
        }
        if (json.has("variants")) {
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("variants").entrySet()) {
                JsonElement v = e.getValue();
                if (v.isJsonArray() && v.getAsJsonArray().size() > 0) {
                    v = v.getAsJsonArray().get(0);
                }
                if (v.isJsonObject() && v.getAsJsonObject().has("model")) {
                    return v.getAsJsonObject().get("model").getAsString();
                }
            }
        }
        if (json.has("multipart")) {
            for (JsonElement part : json.getAsJsonArray("multipart")) {
                if (part.isJsonObject()) {
                    JsonObject apply = part.getAsJsonObject().has("apply")
                            ? part.getAsJsonObject().getAsJsonObject("apply") : null;
                    if (apply != null && apply.has("model")) {
                        return apply.get("model").getAsString();
                    }
                }
            }
        }
        return null;
    }

    private static JsonObject readModel(String modelId) {
        String ns = modelId.contains(":") ? modelId.substring(0, modelId.indexOf(':')) : "minecraft";
        String path = modelId.contains(":") ? modelId.substring(modelId.indexOf(':') + 1) : modelId;
        return readJson(ns, "models/" + path + ".json");
    }

    private static JsonObject readJson(String namespace, String path) {
        try {
            Path file = findResource(namespace, "assets/" + namespace + "/" + path);
            if (file == null) {
                return null;
            }
            try (InputStream in = Files.newInputStream(file)) {
                return JsonParser.parseString(
                        new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static Path findResource(String namespace, String path) {
        try {
            var info = ModList.get().getModFileById(namespace);
            if (info == null) {
                return null;
            }
            Object modFile = info.getClass().getMethod("getFile").invoke(info);
            Method find = modFile.getClass().getMethod("findResource", String[].class);
            Object result = find.invoke(modFile, (Object) new String[]{path});
            return result instanceof Path p ? p : null;
        } catch (Exception e) {
            return null;
        }
    }
}
