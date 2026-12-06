package com.gallium0202.createcolorfulcasing.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.loading.FMLPaths;

/**
 * 每个玻璃机壳、每个贴图组独立的四角厚度配置。
 *
 * <pre>
 * [default]
 * sizes = [3, 3, 3, 3]
 *
 * ["create_colorful_casing:railway_glass_casing"]
 * end  = [3, 3, 3, 3]
 * side = [3, 3, 3, 3]
 * </pre>
 * 数组顺序 tl,tr,bl,br；3 表示只用 3px 边环。
 */
@OnlyIn(Dist.CLIENT)
public final class CornerConfig {
    private static final int MIN = 3;
    private static final int MAX = 8;
    private static final int[] DEFAULT = {3, 3, 3, 3};

    private static final Pattern SECTION = Pattern.compile("^\\[\\s*\"?(.+?)\"?\\s*\\]$");
    private static final Pattern ENTRY = Pattern.compile("^([A-Za-z0-9_]+)\\s*=\\s*\\[([^\\]]*)\\]$");

    private static final Map<String, Map<String, int[]>> VALUES = new LinkedHashMap<>();
    private static int[] defaultSizes = {3, 3, 3, 3};

    private CornerConfig() {
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get()
                .resolve(CreateColorfulCasing.MODID)
                .resolve("corners.toml");
    }

    public static synchronized void reload() {
        Path path = file();
        if (!Files.isRegularFile(path)) {
            writeTemplate(path);
        } else {
            parse(path);
            appendMissing(path);
            parse(path);
        }
    }

    public static int[] sizes(Block glass, String label) {
        Map<String, int[]> perFace = VALUES.get(BuiltInRegistries.BLOCK.getKey(glass).toString());
        if (perFace == null) {
            return defaultSizes;
        }
        return perFace.getOrDefault(label, defaultSizes);
    }

    // ---------------- 文件 ----------------

    private static void writeTemplate(Path path) {
        StringBuilder out = new StringBuilder();
        out.append("# 玻璃机壳逐面四角采样厚度：tl,tr,bl,br（左上、右上、左下、右下）\n");
        out.append("# 3~8；3 表示只用 3px 边环。修改后按 F3+T 重载资源。\n\n");
        out.append("[default]\n");
        out.append("sizes = [3, 3, 3, 3]\n");

        // 预留：玩家要手动填写默认角厚的机壳
        out.append("\n# ===================== 手动填写区 =====================\n");
        out.append("# 下面三台机壳默认角厚留给你填，改完后按 F3+T 生效。\n");
        out.append("# 数组顺序：tl, tr, bl, br（左上、右上、左下、右下），取值 3~8。\n");

        Map<String, String> reserved = new java.util.LinkedHashMap<>();
        reserved.put("create_colorful_casing:railway_glass_casing", "列车机壳：end = 顶/底，side = 四个侧面");
        reserved.put("create_colorful_casing:refined_radiance_glass_casing", "光辉机壳：all = 六面");
        reserved.put("create_colorful_casing:copper_glass_casing", "铜机壳：all = 六面");

        Set<String> written = new LinkedHashSet<>();
        for (Map.Entry<Block, Block> entry : DynamicCasings.activeSources().entrySet()) {
            String id = BuiltInRegistries.BLOCK.getKey(entry.getKey()).toString();
            String hint = reserved.get(id);
            if (hint != null) {
                out.append("\n# ").append(hint).append("\n");
                Map<String, int[]> defs = switch (id) {
                    case "create_colorful_casing:railway_glass_casing" -> Map.of(
                            "end", new int[]{3, 3, 3, 3},
                            "side", new int[]{3, 3, 3, 3});
                    default -> Map.of("all", new int[]{4, 4, 4, 4});
                };
                appendCasing(out, entry.getKey(), entry.getValue(), defs);
                written.add(id);
            }
        }

        out.append("\n# ===================== 其余机壳（自动生成） =====================\n");
        for (Map.Entry<Block, Block> entry : DynamicCasings.activeSources().entrySet()) {
            String id = BuiltInRegistries.BLOCK.getKey(entry.getKey()).toString();
            if (!written.contains(id)) {
                appendCasing(out, entry.getKey(), entry.getValue());
            }
        }
        write(path, out.toString(), false);
        CreateColorfulCasing.LOGGER.info("[CornerConfig] 已生成配置文件: {}", path);
    }

    private static void appendCasing(StringBuilder out, Block glass, Block source) {
        appendCasing(out, glass, source, Map.of());
    }

    private static void appendCasing(StringBuilder out, Block glass, Block source,
                                     Map<String, int[]> defaults) {
        CasingFaces faces = CasingFaces.resolve(source);
        out.append("\n[\"").append(BuiltInRegistries.BLOCK.getKey(glass)).append("\"]\n");
        for (String label : faces.labels()) {
            int[] sizes = defaults.getOrDefault(label, new int[]{3, 3, 3, 3});
            out.append(label).append(" = [").append(sizes[0]).append(", ")
                    .append(sizes[1]).append(", ").append(sizes[2]).append(", ")
                    .append(sizes[3]).append("]\n");
        }
    }

    private static void appendMissing(Path path) {
        Set<String> present = new LinkedHashSet<>(VALUES.keySet());
        StringBuilder out = new StringBuilder();
        int added = 0;
        for (Map.Entry<Block, Block> entry : DynamicCasings.activeSources().entrySet()) {
            String id = BuiltInRegistries.BLOCK.getKey(entry.getKey()).toString();
            if (present.contains(id)) {
                continue;
            }
            appendCasing(out, entry.getKey(), entry.getValue());
            added++;
        }
        if (added > 0) {
            write(path, "\n# 自动补全\n" + out, true);
            CreateColorfulCasing.LOGGER.info("[CornerConfig] 补全 {} 个机壳配置", added);
        }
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
        VALUES.clear();
        defaultSizes = new int[]{3, 3, 3, 3};
        String section = null;
        Map<String, int[]> current = null;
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
                        current = null;
                    } else {
                        current = new LinkedHashMap<>();
                        VALUES.put(section, current);
                    }
                    continue;
                }
                Matcher em = ENTRY.matcher(line);
                if (!em.matches()) {
                    continue;
                }
                int[] sizes = parseSizes(em.group(2));
                if ("default".equals(section)) {
                    defaultSizes = sizes;
                } else if ("sizes".equals(em.group(1)) && current != null && current.isEmpty()) {
                    current.put("all", sizes);
                } else if (current != null) {
                    current.put(em.group(1), sizes);
                }
            }
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[CornerConfig] 读取配置失败: {}", path, e);
        }
        CreateColorfulCasing.LOGGER.info("[CornerConfig] 解析结果: {} default={}",
                VALUES, java.util.Arrays.toString(defaultSizes));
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
