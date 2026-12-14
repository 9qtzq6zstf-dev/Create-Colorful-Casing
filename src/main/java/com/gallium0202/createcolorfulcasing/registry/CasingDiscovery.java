package com.gallium0202.createcolorfulcasing.registry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.locating.IModFile;

/** 从已安装模组资源中发现候选来源，不依赖来源方块的注册顺序。 */
final class CasingDiscovery {
    private CasingDiscovery() {
    }

    static List<ResourceLocation> scanCasingIds() {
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

    /** rel 形如 <ns>/blockstates/xxx_casing.json；保持既有筛选与资源检查顺序。 */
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
        String primary = SourceCasingResources.primaryTexture(id);
        if (primary == null) {
            return;
        }
        ResourceLocation tex = primary.contains(":")
                ? ResourceLocation.parse(primary)
                : ResourceLocation.fromNamespaceAndPath(ns, primary);
        if (SourceCasingResources.findResource(tex.getNamespace(),
                "assets/" + tex.getNamespace() + "/textures/" + tex.getPath() + ".png") == null) {
            return;
        }
        if (SourceCasingResources.textureOpaque(id)) {
            ids.add(id);
        } else {
            CreateColorfulCasing.LOGGER.debug("[DynamicCasings] 跳过半透明机壳: {}", id);
        }
    }
}
