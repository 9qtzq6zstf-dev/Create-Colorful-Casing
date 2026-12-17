package com.gallium0202.createcolorfulcasing.registry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.locating.IModFile;

/**
 * 扫描所有已安装 mod 的 {@code assets/<ns>/blockstates/*_casing.json}，
 * 为每个机壳动态注册玻璃版本。
 *
 * <p>不依赖方块是否已经注册（因此不受模组加载顺序影响），也不依赖标签。</p>
 */
public final class DynamicCasings {
    /** 玻璃机壳 -> 源机壳 id */
    public static final Map<Block, ResourceLocation> SOURCE_IDS = new IdentityHashMap<>();
    /** 玻璃机壳 -> 外观样式（普通 / 通透） */
    public static final Map<Block, CasingStyle> STYLES = new IdentityHashMap<>();
    private record SourceStyle(ResourceLocation source, CasingStyle style) {}
    private static final Map<SourceStyle, Block> GLASS_BY_SOURCE_STYLE = new java.util.HashMap<>();
    /** 动态生成的物品（供创造栏使用） */
    public static final List<DeferredItem<? extends Item>> ITEMS = new ArrayList<>();

    private static final Map<String, Set<String>> LEGACY_NAMES = new java.util.LinkedHashMap<>();

    private DynamicCasings() {
    }

    /** 源机壳方块；不存在时返回 null（注册表 get 对缺失 id 会返回 AIR）。 */
    public static Block source(Block glassBlock) {
        ResourceLocation id = SOURCE_IDS.get(glassBlock);
        if (id == null) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
    }

    public static ResourceLocation sourceId(Block glassBlock) {
        return SOURCE_IDS.get(glassBlock);
    }

    public static CasingStyle style(Block glassBlock) {
        return STYLES.getOrDefault(glassBlock, CasingStyle.NORMAL);
    }

    public static Block glassForSource(Block source) {
        return glassForSource(source, CasingStyle.NORMAL);
    }

    public static Block glassForSource(Block source, CasingStyle style) {
        return GLASS_BY_SOURCE_STYLE.get(new SourceStyle(BuiltInRegistries.BLOCK.getKey(source), style));
    }

    /** 源方块存在且未被显式隐藏。 */
    public static boolean isActive(Block glassBlock) {
        Block source = source(glassBlock);
        return source != null && !HiddenCasings.isHidden(SOURCE_IDS.get(glassBlock));
    }

    /** 当前可用的机壳：已注册且不透明。 */
    public static Map<Block, Block> activeSources() {
        Map<Block, Block> map = new java.util.LinkedHashMap<>();
        for (Map.Entry<Block, ResourceLocation> e : SOURCE_IDS.entrySet()) {
            Block source = source(e.getKey());
            if (source != null && !HiddenCasings.isHidden(e.getValue())) {
                map.put(e.getKey(), source);
            }
        }
        return map;
    }

    public static void onRegisterBlocks(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.BLOCK)) {
            return;
        }
        List<ResourceLocation> sourceIds = scanCasingIds();
        sourceIds.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        for (ResourceLocation sourceId : sourceIds) {
            if (!shouldGenerate(sourceId)) {
                continue;
            }
            String name = CasingNames.glassPath(sourceId.getNamespace(), sourceId.getPath());
            String legacy = CasingNames.legacyPath(sourceId.getPath());
            addLegacyName(legacy, name);
            addLegacyName(sourceId.getNamespace() + "_" + legacy, name);
            String base = name.substring(0, name.length() - "_glass_casing".length());
            for (CasingStyle style : CasingStyle.values()) {
                registerGlass(event, sourceId, base + style.registrySuffix(), style);
            }
        }
        registerLegacyAliases(event);
        HiddenCasings.load();
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            com.gallium0202.createcolorfulcasing.client.CasingCT.registerAll();
        }
        CreateColorfulCasing.LOGGER.info("[DynamicCasings] 共注册 {} 个玻璃机壳", SOURCE_IDS.size());
    }

    /** 个别附属只允许特定源机壳参与自动变体，其余保持原样。 */
    private static boolean shouldGenerate(ResourceLocation sourceId) {
        if ("create_mixed_casing".equals(sourceId.getNamespace())) {
            return "iron_casing".equals(sourceId.getPath());
        }
        return true;
    }

    private static void registerGlass(RegisterEvent event, ResourceLocation sourceId,
                                     String name, CasingStyle style) {
        ResourceLocation glassId = ResourceLocation.fromNamespaceAndPath(
                CreateColorfulCasing.MODID, name);
        Block glass = new GlassCasingBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS), sourceId, style);
        event.register(Registries.BLOCK, glassId, () -> glass);
        SOURCE_IDS.put(glass, sourceId);
        STYLES.put(glass, style);
        GLASS_BY_SOURCE_STYLE.put(new SourceStyle(sourceId, style), glass);
        ITEMS.add(CreateColorfulCasing.ITEMS.register(name,
                () -> new GlassCasingItem((GlassCasingBlock) glass, new Item.Properties())));
    }

    private static void addLegacyName(String legacy, String canonical) {
        LEGACY_NAMES.computeIfAbsent(legacy, key -> new LinkedHashSet<>()).add(canonical);
    }

    /** 旧的短名称仅在来源唯一时迁移；有歧义的名称不能安全猜测。 */
    public static void registerLegacyAliases(RegisterEvent event) {
        boolean blocks = event.getRegistryKey().equals(Registries.BLOCK);
        boolean items = event.getRegistryKey().equals(Registries.ITEM);
        if (!blocks && !items) {
            return;
        }
        String[] suffixes = blocks
                ? new String[]{"", "_encased_shaft", "_encased_cogwheel", "_encased_large_cogwheel",
                        "_glass_encased_pipe", "_glass_encased_window_pipe"}
                : new String[]{"", "_glass_encased_pipe", "_glass_encased_window_pipe"};
        LEGACY_NAMES.forEach((legacy, targets) -> {
            if (targets.size() != 1) {
                if (blocks) {
                    CreateColorfulCasing.LOGGER.warn(
                            "[DynamicCasings] 旧 ID {} 来源不唯一，无法自动迁移: {}", legacy, targets);
                }
                return;
            }
            String target = targets.iterator().next();
            for (String suffix : suffixes) {
                ResourceLocation from = ResourceLocation.fromNamespaceAndPath(
                        CreateColorfulCasing.MODID, legacy + suffix);
                ResourceLocation to = ResourceLocation.fromNamespaceAndPath(
                        CreateColorfulCasing.MODID, target + suffix);
                if (blocks) {
                    BuiltInRegistries.BLOCK.addAlias(from, to);
                } else {
                    BuiltInRegistries.ITEM.addAlias(from, to);
                }
            }
        });
    }

    public static void registerLegacyAliasesForBlocks() {
        String[] suffixes = {"_encased_shaft", "_encased_cogwheel", "_encased_large_cogwheel",
                "_glass_encased_pipe", "_glass_encased_window_pipe"};
        LEGACY_NAMES.forEach((legacy, targets) -> {
            if (targets.size() == 1) {
                for (String suffix : suffixes) {
                    BuiltInRegistries.BLOCK.addAlias(ResourceLocation.fromNamespaceAndPath(
                            CreateColorfulCasing.MODID, legacy + suffix), ResourceLocation.fromNamespaceAndPath(
                            CreateColorfulCasing.MODID, targets.iterator().next() + suffix));
                }
            }
        });
    }

    // ---------------- 扫描 ----------------

    /** 机壳贴图是否完全不透明：按 blockstate -> model 链找主贴图。 */
    public static boolean textureOpaque(ResourceLocation blockId) {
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
    private static String primaryTexture(ResourceLocation blockId) {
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

    private static String modelFromBlockstate(com.google.gson.JsonObject json) {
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

    public static com.google.gson.JsonObject readJson(String namespace, String path) {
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

    public static java.nio.file.Path findResource(String namespace, String path) {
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

    private static List<ResourceLocation> scanCasingIds() {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        for (IModFileInfo info : ModList.get().getModFiles()) {
            IModFile file = info.getFile();
            if (file == null) {
                continue;
            }
            Path path;
            try {
                path = file.getFilePath();
            } catch (Exception e) {
                continue;
            }
            if (path == null) {
                continue;
            }
            if (Files.isDirectory(path)) {
                scanDirectory(path, ids);
            } else {
                scanJar(path, ids);
            }
        }
        return new ArrayList<>(ids);
    }

    private static void scanDirectory(Path root, Set<ResourceLocation> ids) {
        Path assets = root.resolve("assets");
        if (!Files.isDirectory(assets)) {
            return;
        }
        try (var stream = Files.walk(assets)) {
            stream.filter(Files::isRegularFile).forEach(p -> {
                String rel = assets.relativize(p).toString().replace('\\', '/');
                accept(rel, ids);
            });
        } catch (IOException ignored) {
        }
    }

    private static void scanJar(Path jar, Set<ResourceLocation> ids) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry entry = en.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String entryName = entry.getName();
                if (entryName.startsWith("assets/")) {
                    entryName = entryName.substring("assets/".length());
                }
                accept(entryName, ids);
            }
        } catch (IOException ignored) {
        }
    }

    /** rel 形如 <ns>/blockstates/xxx_casing.json */
    private static void accept(String rel, Set<ResourceLocation> ids) {
        String[] parts = rel.split("/");
        if (parts.length != 3 || !"blockstates".equals(parts[1])) {
            return;
        }
        String ns = parts[0];
        String file = parts[2];
        if (!file.endsWith("_casing.json")) {
            return;
        }
        String path = file.substring(0, file.length() - ".json".length());
        if (CreateColorfulCasing.MODID.equals(ns)) {
            return;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.contains("glass") || lower.contains("crystal") || lower.contains("prismatic")) {
            return;
        }
        // 判定信号 1：blockstate 文件名以 _casing 结尾（误伤最少）
        if (!lower.endsWith("_casing")) {
            return;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ns, path);
        String primary = primaryTexture(id);
        if (primary == null) {
            return;
        }
        ResourceLocation tex = primary.contains(":")
                ? ResourceLocation.parse(primary)
                : ResourceLocation.fromNamespaceAndPath(ns, primary);
        if (findResource(tex.getNamespace(),
                "assets/" + tex.getNamespace() + "/textures/" + tex.getPath() + ".png") == null) {
            return;
        }
        if (textureOpaque(id)) {
            ids.add(id);
        } else {
            CreateColorfulCasing.LOGGER.debug("[DynamicCasings] 跳过半透明机壳: {}", id);
        }
    }
}
