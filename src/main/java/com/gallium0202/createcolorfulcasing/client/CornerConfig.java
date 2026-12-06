package com.gallium0202.createcolorfulcasing.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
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
 * 每个玻璃机壳独立的四角厚度配置。
 *
 * <p>文件：{@code config/create_colorful_casing/corners.toml}</p>
 * <pre>
 * [default]
 * sizes = [3, 3, 3, 3]
 *
 * ["create:andesite_casing"]
 * sizes = [4, 4, 4, 4]
 * </pre>
 * 顺序为 左上、右上、左下、右下；3 表示只用 3px 边环。
 */
@OnlyIn(Dist.CLIENT)
public final class CornerConfig {
    private static final int MIN = 3;
    private static final int MAX = 8;
    private static final int[] DEFAULT = {3, 3, 3, 3};

    private static final Pattern SECTION = Pattern.compile("^\\[\\s*\"?(.+?)\"?\\s*\\]$");
    private static final Pattern SIZES = Pattern.compile("sizes\\s*=\\s*\\[([^\\]]*)\\]");

    private static final Map<String, int[]> VALUES = new HashMap<>();

    private CornerConfig() {
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get()
                .resolve(CreateColorfulCasing.MODID)
                .resolve("corners.toml");
    }

    /** 图集拼接前调用：读取配置，缺失条目自动补全。 */
    public static synchronized void reload() {
        Path path = file();
        if (!Files.isRegularFile(path)) {
            writeFile(path, new LinkedHashSet<>());
        } else {
            parse(path);
        }

        Set<String> missing = new LinkedHashSet<>();
        for (Block glass : DynamicCasings.SOURCE_CASINGS.keySet()) {
            String id = BuiltInRegistries.BLOCK.getKey(glass).toString();
            if (!VALUES.containsKey(id)) {
                missing.add(id);
            }
        }
        if (!missing.isEmpty()) {
            appendMissing(path, missing);
            parse(path);
        }
    }

    /** 返回 tl,tr,bl,br 四个厚度。 */
    public static int[] sizes(Block glass) {
        return VALUES.getOrDefault(BuiltInRegistries.BLOCK.getKey(glass).toString(), DEFAULT);
    }

    // ---------------- 读写 ----------------

    private static void writeFile(Path path, Set<String> casings) {
        StringBuilder out = new StringBuilder();
        out.append("# 玻璃机壳四角采样厚度（左、上、右、下 为 tl,tr,bl,br）\n");
        out.append("# 取值 3~8；3 表示只用 3px 边环，不额外采样角。\n");
        out.append("# 修改后按 F3+T 重新加载资源即可生效。\n\n");
        out.append("[default]\n");
        out.append("sizes = [3, 3, 3, 3]\n");
        for (String id : casings) {
            out.append("\n[\"").append(id).append("\"]\n");
            out.append("sizes = [3, 3, 3, 3]\n");
        }
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, out.toString(), StandardCharsets.UTF_8);
            CreateColorfulCasing.LOGGER.info("[CornerConfig] 已生成配置文件: {}", path);
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[CornerConfig] 写入配置失败: {}", path, e);
        }
    }

    private static void appendMissing(Path path, Set<String> missing) {
        StringBuilder out = new StringBuilder();
        out.append("\n# 新注册的机壳（自动补全，默认 3）\n");
        for (String id : missing) {
            out.append("[\"").append(id).append("\"]\n");
            out.append("sizes = [3, 3, 3, 3]\n");
        }
        try {
            Files.writeString(path, out.toString(), StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.APPEND);
            CreateColorfulCasing.LOGGER.info("[CornerConfig] 补全 {} 个机壳配置", missing.size());
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[CornerConfig] 追加配置失败: {}", path, e);
        }
    }

    private static void parse(Path path) {
        VALUES.clear();
        String section = null;
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                Matcher sectionMatcher = SECTION.matcher(line);
                if (sectionMatcher.matches()) {
                    section = sectionMatcher.group(1);
                    continue;
                }
                if (section != null) {
                    Matcher sizesMatcher = SIZES.matcher(line);
                    if (sizesMatcher.find()) {
                        int[] sizes = parseSizes(sizesMatcher.group(1));
                        if ("default".equals(section)) {
                            Arrays.fill(DEFAULT, 3);
                            System.arraycopy(sizes, 0, DEFAULT, 0, 4);
                        } else {
                            VALUES.put(section, sizes);
                        }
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
                int value = Integer.parseInt(parts[i].trim());
                out[i] = Math.max(MIN, Math.min(MAX, value));
            } catch (NumberFormatException ignored) {
                out[i] = 3;
            }
        }
        return out;
    }
}
