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
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.locating.IModFile;

/**
 * 扫描所有已安装 mod 的 {@code assets/<ns>/blockstates/*_casing.json}，
 * 为每个机壳动态注册玻璃版本。
 *
 * <p>在来源方块注册完毕后核对真实注册项，不为只有资源、未注册的废案生成变体。</p>
 */
public final class DynamicCasings {
    /** 玻璃机壳 -> 源机壳 id */
    public static final Map<Block, ResourceLocation> SOURCE_IDS = new IdentityHashMap<>();
    /** 玻璃机壳 -> 外观样式（普通 / 通透） */
    public static final Map<Block, CasingStyle> STYLES = new IdentityHashMap<>();
    private record SourceStyle(ResourceLocation source, CasingStyle style) {}
    private static final Map<SourceStyle, Block> GLASS_BY_SOURCE_STYLE = new java.util.HashMap<>();
    /** 动态生成的物品（供创造栏使用） */
    public static final List<java.util.function.Supplier<? extends Item>> ITEMS = new ArrayList<>();
    private static boolean registered;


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
        // NeoForge 按 BLOCK、ITEM 顺序完成各模组事件，此时来源 BLOCK 已全部注册且注册表尚未冻结。
        // 与现有包壳工厂相同，在 ITEM 阶段创建独立方块，再直接注册对应物品。
        if (!event.getRegistryKey().equals(Registries.ITEM) || registered) {
            return;
        }
        registered = true;
        List<ResourceLocation> sourceIds = scanCasingIds();
        sourceIds.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        for (ResourceLocation sourceId : sourceIds) {
            if (!shouldGenerate(sourceId)) {
                continue;
            }
            String name = CasingNames.glassPath(sourceId.getNamespace(), sourceId.getPath());
            String base = name.substring(0, name.length() - "_glass_casing".length());
            for (CasingStyle style : CasingStyle.values()) {
                registerGlass(event, sourceId, base + style.registrySuffix(), style);
            }
        }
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
        if ("createpropulsion".equals(sourceId.getNamespace())) {
            return "platinum_casing".equals(sourceId.getPath());
        }
        return true;
    }

    private static void registerGlass(RegisterEvent event, ResourceLocation sourceId,
                                     String name, CasingStyle style) {
        ResourceLocation glassId = ResourceLocation.fromNamespaceAndPath(
                CreateColorfulCasing.MODID, name);
        Block glass = style == CasingStyle.GLOW
                ? new GlowBlocks.Casing(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS), sourceId)
                : new GlassCasingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS), sourceId, style);
        net.minecraft.core.Registry.register(BuiltInRegistries.BLOCK, glassId, glass);
        SOURCE_IDS.put(glass, sourceId);
        STYLES.put(glass, style);
        GLASS_BY_SOURCE_STYLE.put(new SourceStyle(sourceId, style), glass);
        Item item = new GlassCasingItem((GlassCasingBlock) glass, new Item.Properties());
        event.register(Registries.ITEM, glassId, () -> item);
        ITEMS.add(() -> item);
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
            if (info != null) {
                Path candidate = info.getFile().findResource(path);
                if (Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
            // 资源命名空间不一定等于 mod ID，保留既有优先来源后检查其他模组资源根。
            for (IModFileInfo other : ModList.get().getModFiles()) {
                if (other == info) {
                    continue;
                }
                Path candidate = other.getFile().findResource(path);
                if (Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
            return null;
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
        Map<ResourceLocation, Boolean> opacity = new java.util.HashMap<>();
        List<ResourceLocation> accepted = new ArrayList<>();
        for (ResourceLocation id : ids) {
            if (BuiltInRegistries.BLOCK.getOptional(id).isEmpty() || !shouldGenerate(id)) {
                continue;
            }
            try {
                String primary = primaryTexture(id);
                if (primary == null) {
                    continue;
                }
                ResourceLocation texture = primary.contains(":") ? ResourceLocation.parse(primary)
                        : ResourceLocation.fromNamespaceAndPath(id.getNamespace(), primary);
                if (opacity.computeIfAbsent(texture, DynamicCasings::confirmedOpaque)) {
                    accepted.add(id);
                }
            } catch (RuntimeException e) {
                CreateColorfulCasing.LOGGER.debug("[DynamicCasings] 跳过无法确认资源的候选: {}", id, e);
            }
        }
        return accepted;
    }

    /** 自动发现采用严格规则；公共 textureOpaque 的历史异常回退语义保持不变。 */
    private static boolean confirmedOpaque(ResourceLocation texture) {
        Path png = findResource(texture.getNamespace(),
                "assets/" + texture.getNamespace() + "/textures/" + texture.getPath() + ".png");
        if (png == null) {
            return false;
        }
        try (var in = Files.newInputStream(png)) {
            var image = javax.imageio.ImageIO.read(in);
            if (image == null) {
                return false;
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
            CreateColorfulCasing.LOGGER.debug("[DynamicCasings] 无法确认贴图透明度: {}", texture, e);
            return false;
        }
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
                if (!entryName.startsWith("assets/")) {
                    continue;
                }
                entryName = entryName.substring("assets/".length());
                accept(entryName, ids);
            }
        } catch (IOException ignored) {
        }
    }

    /** rel 形如 <ns>/blockstates/xxx_casing.json */
    private static void accept(String rel, Set<ResourceLocation> ids) {
        String[] parts = rel.split("/", 3);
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
        ResourceLocation id = ResourceLocation.tryBuild(ns, path);
        if (id != null) {
            ids.add(id);
        }
    }
}
