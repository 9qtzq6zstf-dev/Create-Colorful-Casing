package com.gallium0202.createcolorfulcasing.registry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

/**
 * 显式隐藏列表：按源机壳 id 隐藏其玻璃版本。
 * 文件：config/create_colorful_casing/hidden_casings.toml
 */
public final class HiddenCasings {
    private static final String FILE_NAME = "hidden_casings.toml";
    private static Set<String> hidden = new LinkedHashSet<>();

    private HiddenCasings() {
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get()
                .resolve(CreateColorfulCasing.MODID)
                .resolve(FILE_NAME);
    }

    public static synchronized void load() {
        Path path = file();
        if (!Files.isRegularFile(path)) {
            writeTemplate(path);
        }
        hidden = new LinkedHashSet<>();
        try {
            for (String raw : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq < 0) {
                    continue;
                }
                String value = line.substring(eq + 1).trim();
                if (value.startsWith("[") && value.endsWith("]")) {
                    value = value.substring(1, value.length() - 1);
                }
                for (String part : value.split(",")) {
                    String id = part.trim().replace("\"", "").replace("'", "");
                    if (!id.isEmpty()) {
                        hidden.add(id);
                    }
                }
            }
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[HiddenCasings] 读取失败: {}", path, e);
        }
        CreateColorfulCasing.LOGGER.info("[HiddenCasings] 隐藏列表: {}", hidden);
    }

    public static boolean isHidden(ResourceLocation sourceId) {
        return sourceId != null && hidden.contains(sourceId.toString());
    }

    private static void writeTemplate(Path path) {
        String text = "# 按源机壳 id 隐藏其玻璃版本（方块仍注册，但不生成模型/贴图、不进创造栏）\n"
                + "# 例：casings = [\"create:andesite_casing\"]\n"
                + "casings = []\n";
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, text, StandardCharsets.UTF_8);
            CreateColorfulCasing.LOGGER.info("[HiddenCasings] 已生成配置文件: {}", path);
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.error("[HiddenCasings] 写入失败: {}", path, e);
        }
    }
}
