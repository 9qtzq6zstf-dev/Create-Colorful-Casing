package com.gallium0202.createcolorfulcasing.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.loading.FMLPaths;

/** 横幅标题覆盖：config/create_colorful_casing/banners.toml */
@OnlyIn(Dist.CLIENT)
public final class BannerConfig {
    private static final String FILE_NAME = "banners.toml";
    private static Map<String, String> overrides = new LinkedHashMap<>();

    private BannerConfig() {
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(CreateColorfulCasing.MODID).resolve(FILE_NAME);
    }

    public static synchronized void load() {
        Path path = file();
        if (!Files.isRegularFile(path)) {
            writeTemplate(path);
        }
        overrides = new LinkedHashMap<>();
        String section = null;
        try {
            for (String raw : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = line.substring(1, line.length() - 1).trim();
                    continue;
                }
                if (!"namespaces".equals(section)) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq < 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim().replace("\"", "").replace("'", "");
                if (!key.isEmpty() && !value.isEmpty()) {
                    overrides.put(key, value);
                }
            }
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[BannerConfig] 读取失败: {}", path, e);
        }
        CreateColorfulCasing.LOGGER.info("[BannerConfig] 覆盖: {}", overrides);
    }

    public static String override(String namespace) {
        return overrides.get(namespace);
    }

    private static void writeTemplate(Path path) {
        String text = "# 横幅标题覆盖：默认自动使用该 mod 的创造页标题（已本地化）\n"
                + "# 需要指定时填翻译键，例如：\n"
                + "# create = \"itemGroup.create.base\"\n"
                + "[namespaces]\n";
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, text, StandardCharsets.UTF_8);
            CreateColorfulCasing.LOGGER.info("[BannerConfig] 已生成配置文件: {}", path);
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[BannerConfig] 写入失败: {}", path, e);
        }
    }
}
