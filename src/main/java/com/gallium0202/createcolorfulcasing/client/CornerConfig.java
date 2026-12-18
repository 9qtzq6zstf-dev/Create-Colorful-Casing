package com.gallium0202.createcolorfulcasing.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.loading.FMLPaths;

/**
 * 每个玻璃机壳、每个贴图组独立的四角厚度配置。
 *
 * <p>取值优先级：玩家配置条目 &gt; 代码内置例外 &gt; [default]。</p>
 *
 * <pre>
 * [default]
 * sizes = [3, 3, 3, 3]
 *
 * ["create_colorful_casing:copper_glass_casing"]
 * all = [4, 4, 4, 4]
 * </pre>
 */
@OnlyIn(Dist.CLIENT)
public final class CornerConfig {
    private static final int MIN = 3;
    private static final int MAX = 8;
    private static final int[] DEFAULT_OUTER = {3, 3, 3, 3};
    private static final int[] DEFAULT_INNER = {3, 3, 3, 3};

    /** 代码内置例外：按源机壳 id，只写与全局默认不同的机壳。 */
    private static final Map<String, Map<String, int[]>> BUILTIN_OUTER = Map.of(
            "create:copper_casing", Map.of("all", new int[]{4, 4, 4, 4}),
            "create:refined_radiance_casing", Map.of("all", new int[]{4, 4, 4, 4}),
            "create_biotech:biotech_casing", Map.of("all", new int[]{4, 4, 4, 4}),
            "createutilities:void_casing", Map.of("all", new int[]{4, 4, 4, 4}),
            "create:railway_casing", Map.of(
                    "end", new int[]{4, 4, 4, 4},
                    "side", new int[]{4, 4, 3, 3}
            ),
            "create_biotech:explosion_proof_casing", Map.of(
                    "end", new int[]{4, 4, 4, 4},
                    "side", new int[]{4, 4, 3, 3}
            )
    );

    private static final Map<String, Map<String, int[]>> BUILTIN_INNER = Map.of(
            "create:copper_casing", Map.of("all", new int[]{4, 4, 4, 4}),
            "create:refined_radiance_casing", Map.of("all", new int[]{4, 4, 4, 4}),
            "create_biotech:biotech_casing", Map.of("all", new int[]{4, 4, 4, 4}),
            "createutilities:void_casing", Map.of("all", new int[]{4, 4, 4, 4}),
            "create:railway_casing", Map.of("all", new int[]{3, 3, 3, 3}),
            "create_biotech:explosion_proof_casing", Map.of("all", new int[]{3, 3, 3, 3})
    );

    /** 按来源模组命名空间的默认例外：该 mod 的所有机壳。 */
    private static final Map<String, Map<String, int[]>> BY_NAMESPACE = Map.of(
            "createpatina", Map.of("all", new int[]{4, 4, 4, 4})
    );

    private static final Pattern SECTION = Pattern.compile("^\\[\\s*\"?(.+?)\"?\\s*\\]$");
    private static final Pattern ENTRY = Pattern.compile("^([A-Za-z0-9_]+)\\s*=\\s*\\[([^\\]]*)\\]$");

    private static final Map<String, Map<String, int[]>> OUTER = new LinkedHashMap<>();
    private static final Map<String, Map<String, int[]>> INNER = new LinkedHashMap<>();
    private static int[] defaultOuter = {3, 3, 3, 3};
    private static int[] defaultInner = {3, 3, 3, 3};

    private CornerConfig() {
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get()
                .resolve(CreateColorfulCasing.MODID)
                .resolve("corners.toml");
    }

    public static synchronized void reload() {
        Path path = file();
        if (!Files.isRegularFile(path) || isLegacy(path)) {
            writeTemplate(path);
        }
        parse(path);
        appendMissing(path);
        parse(path);
    }

    /** 旧版单组 corner 配置直接改写为新版 outer/inner，不做兼容读取。 */
    private static boolean isLegacy(Path path) {
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            return text.contains("sizes =")
                    || java.util.regex.Pattern.compile("(?m)^\\s*(all|end|side)\\s*=")
                            .matcher(text).find();
        } catch (IOException e) {
            return false;
        }
    }

    /** 玩家配置 > 内置例外 > 全局默认；配置键为源机壳 id。 */
    public static int[] outer(Block glass, String label) {
        return sizes(glass, label, OUTER, true);
    }

    public static int[] inner(Block glass, String label) {
        return sizes(glass, label, INNER, false);
    }

    private static int[] sizes(Block glass, String label,
                               Map<String, Map<String, int[]>> values, boolean outer) {
        ResourceLocation sourceId = DynamicCasings.sourceId(glass);
        String sourceKey = sourceId == null
                ? BuiltInRegistries.BLOCK.getKey(glass).toString()
                : sourceId.toString();
        Map<String, int[]> perFace = values.get(sourceKey);
        if (perFace != null) {
            if (perFace.containsKey(label)) {
                return perFace.get(label);
            }
            if (perFace.containsKey("all")) {
                return perFace.get("all");
            }
        }
        return builtin(sourceKey, label, outer);
    }

    /** 生成配置时用的初始值。 */
    private static int[] builtin(String sourceKey, String label, boolean outer) {
        int[] fallback = outer ? defaultOuter : defaultInner;
        Map<String, int[]> perFace = (outer ? BUILTIN_OUTER : BUILTIN_INNER).get(sourceKey);
        if (perFace != null) {
            return perFace.getOrDefault(label, perFace.getOrDefault("all", fallback));
        }
        int colon = sourceKey.indexOf(':');
        String namespace = colon > 0 ? sourceKey.substring(0, colon) : sourceKey;
        Map<String, int[]> byNamespace = BY_NAMESPACE.get(namespace);
        if (byNamespace != null) {
            return byNamespace.getOrDefault(label, byNamespace.getOrDefault("all", fallback));
        }
        return fallback;
    }

    // ---------------- 文件 ----------------

    private static void writeTemplate(Path path) {
        StringBuilder out = new StringBuilder();
        out.append("# 玻璃机壳逐面四角采样厚度：tl,tr,bl,br（左上、右上、左下、右下）。\n");
        out.append("# outer 控制外角，inner 控制内角；取值 3~8，3 表示只用 3px 边环。\n");
        out.append("# 修改后按 F3+T 重载资源。段落按【源机壳 id】命名，所有衍生变体共享配置。\n");
        out.append("# 铜/光辉/生物科技/虚空/Patina 默认 4，其余默认 3。\n\n");
        out.append("[default]\n");
        out.append("outer = [3, 3, 3, 3]\n");
        out.append("inner = [3, 3, 3, 3]\n");

        Map<String, java.util.List<Block>> groups = new java.util.LinkedHashMap<>();
        for (Block glass : DynamicCasings.activeSources().keySet()) {
            ResourceLocation sourceId = DynamicCasings.sourceId(glass);
            if (sourceId == null) {
                continue;
            }
            groups.computeIfAbsent(sourceId.getNamespace(), k -> new java.util.ArrayList<>())
                    .add(glass);
        }
        java.util.List<String> order = new java.util.ArrayList<>(groups.keySet());
        order.sort((a, b) -> {
            if (a.equals("create")) {
                return -1;
            }
            if (b.equals("create")) {
                return 1;
            }
            return a.compareTo(b);
        });
        for (String namespace : order) {
            out.append(header(namespace));
            for (Block glass : groups.get(namespace)) {
                appendCasing(out, glass);
            }
        }
        write(path, out.toString(), false);
        CreateColorfulCasing.LOGGER.info("[CornerConfig] 已生成配置文件: {}", path);
    }

    private static void appendCasing(StringBuilder out, Block glass) {
        if (DynamicCasings.style(glass) != com.gallium0202.createcolorfulcasing.registry.CasingStyle.NORMAL) {
            return;
        }
        Block source = DynamicCasings.source(glass);
        if (source == null) {
            return;
        }
        String id = BuiltInRegistries.BLOCK.getKey(glass).toString();
        CasingFaces faces = CasingFaces.resolve(source);
        ResourceLocation sourceId = DynamicCasings.sourceId(glass);
        String sourceKey = sourceId == null ? id : sourceId.toString();
        int colon = sourceKey.indexOf(':');
        String namespace = colon > 0 ? sourceKey.substring(0, colon) : sourceKey;
        boolean special = BUILTIN_OUTER.containsKey(sourceKey)
                || BUILTIN_INNER.containsKey(sourceKey)
                || BY_NAMESPACE.containsKey(namespace);
        out.append("\n# ").append(special ? "内置默认 4" : "默认 3")
                .append("（源机壳 ").append(sourceKey).append("）\n");
        out.append("[\"").append(sourceKey).append("\"]\n");
        java.util.List<String> labels = faces.labels();
        if (labels.isEmpty()) {
            return;
        }
        int[] firstOuter = builtin(sourceKey, labels.get(0), true);
        int[] firstInner = builtin(sourceKey, labels.get(0), false);
        boolean outerAll = labels.stream().allMatch(
                label -> java.util.Arrays.equals(firstOuter, builtin(sourceKey, label, true)));
        boolean innerAll = labels.stream().allMatch(
                label -> java.util.Arrays.equals(firstInner, builtin(sourceKey, label, false)));
        if (outerAll) {
            appendSizes(out, "all_outer", firstOuter);
        }
        if (innerAll) {
            appendSizes(out, "all_inner", firstInner);
        }
        for (String label : labels) {
            if (!outerAll) {
                appendSizes(out, label + "_outer", builtin(sourceKey, label, true));
            }
            if (!innerAll) {
                appendSizes(out, label + "_inner", builtin(sourceKey, label, false));
            }
        }
    }

    private static void appendSizes(StringBuilder out, String key, int[] sizes) {
        out.append(key).append(" = [").append(sizes[0]).append(", ")
                .append(sizes[1]).append(", ").append(sizes[2]).append(", ")
                .append(sizes[3]).append("]\n");
    }

    private static String header(String namespace) {
        String name = com.gallium0202.createcolorfulcasing.client.CreativeTabTitles
                .displayName(namespace);
        String line = "# " + "=".repeat(69);
        return "\n" + line + "\n#  " + name + "  (" + namespace + ")\n" + line + "\n";
    }

    private static void appendMissing(Path path) {
        Set<String> present = new java.util.LinkedHashSet<>(OUTER.keySet());
        Map<String, java.util.List<Block>> groups = new java.util.LinkedHashMap<>();
        int added = 0;
        for (Block glass : DynamicCasings.activeSources().keySet()) {
            ResourceLocation sourceId = DynamicCasings.sourceId(glass);
            String id = BuiltInRegistries.BLOCK.getKey(glass).toString();
            String sourceKey = sourceId == null ? id : sourceId.toString();
            if (present.contains(sourceKey)) {
                continue;
            }
            groups.computeIfAbsent(sourceId == null ? "" : sourceId.getNamespace(),
                    k -> new java.util.ArrayList<>()).add(glass);
            added++;
        }
        if (added == 0) {
            return;
        }
        StringBuilder out = new StringBuilder("\n# 自动补全\n");
        for (Map.Entry<String, java.util.List<Block>> entry : groups.entrySet()) {
            out.append(header(entry.getKey()));
            for (Block glass : entry.getValue()) {
                appendCasing(out, glass);
            }
        }
        write(path, out.toString(), true);
        CreateColorfulCasing.LOGGER.info("[CornerConfig] 补全 {} 个机壳配置", added);
    }

    private static void write(Path path, String text, boolean append) {
        try {
            Files.createDirectories(path.getParent());
            if (append) {
                Files.writeString(path, text, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
            } else {
                Files.writeString(path, text, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[CornerConfig] 写入配置失败: {}", path, e);
        }
    }

    private static void parse(Path path) {
        OUTER.clear();
        INNER.clear();
        defaultOuter = new int[]{3, 3, 3, 3};
        defaultInner = new int[]{3, 3, 3, 3};
        String section = null;
        Map<String, int[]> currentOuter = null;
        Map<String, int[]> currentInner = null;
        try {
            for (String raw : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                Matcher sm = SECTION.matcher(line);
                if (sm.matches()) {
                    section = sm.group(1);
                    if ("default".equals(section)) {
                        currentOuter = null;
                        currentInner = null;
                    } else {
                        currentOuter = new LinkedHashMap<>();
                        currentInner = new LinkedHashMap<>();
                        OUTER.put(section, currentOuter);
                        INNER.put(section, currentInner);
                    }
                    continue;
                }
                Matcher em = ENTRY.matcher(line);
                if (!em.matches()) {
                    continue;
                }
                String key = em.group(1);
                int[] sizes = parseSizes(em.group(2));
                if ("default".equals(section)) {
                    if ("outer".equals(key)) {
                        defaultOuter = sizes;
                    } else if ("inner".equals(key)) {
                        defaultInner = sizes;
                    }
                } else if (currentOuter != null) {
                    if (key.endsWith("_outer")) {
                        currentOuter.put(key.substring(0, key.length() - "_outer".length()), sizes);
                    } else if (key.endsWith("_inner")) {
                        currentInner.put(key.substring(0, key.length() - "_inner".length()), sizes);
                    }
                }
            }
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[CornerConfig] 读取配置失败: {}", path, e);
        }
    }

    private static int[] parseSizes(String raw) {
        int[] out = {3, 3, 3, 3};
        String[] parts = raw.split(",");
        for (int i = 0; i < 4 && i < parts.length; i++) {
            try {
                out[i] = Math.max(MIN, Math.min(MAX, Integer.parseInt(parts[i].trim())));
            } catch (NumberFormatException ignored) {
                out[i] = 3;
            }
        }
        return out;
    }
}
