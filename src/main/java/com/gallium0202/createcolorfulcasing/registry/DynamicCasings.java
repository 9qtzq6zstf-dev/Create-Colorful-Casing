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
    /** 动态生成的物品（供创造栏使用） */
    public static final List<DeferredItem<? extends Item>> ITEMS = new ArrayList<>();

    private static final Set<String> USED_NAMES = new LinkedHashSet<>();

    private DynamicCasings() {
    }

    /** 源机壳方块（运行时解析，此时它一定已注册）。 */
    public static Block source(Block glassBlock) {
        ResourceLocation id = SOURCE_IDS.get(glassBlock);
        return id == null ? null : BuiltInRegistries.BLOCK.get(id);
    }

    public static ResourceLocation sourceId(Block glassBlock) {
        return SOURCE_IDS.get(glassBlock);
    }

    /** 机壳是否已注册（透明机壳在扫描阶段就已排除）。 */
    public static boolean isActive(Block glassBlock) {
        return source(glassBlock) != null;
    }

    /** 当前可用的机壳：已注册且不透明。 */
    public static Map<Block, Block> activeSources() {
        Map<Block, Block> map = new java.util.LinkedHashMap<>();
        for (Map.Entry<Block, ResourceLocation> e : SOURCE_IDS.entrySet()) {
            Block source = source(e.getKey());
            if (source != null) {
                map.put(e.getKey(), source);
            }
        }
        return map;
    }

    public static void onRegisterBlocks(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.BLOCK)) {
            return;
        }
        for (ResourceLocation sourceId : scanCasingIds()) {
            String path = sourceId.getPath();
            String name = path.substring(0, path.length() - "_casing".length()) + "_glass_casing";
            if (!USED_NAMES.add(name)) {
                name = sourceId.getNamespace() + "_" + name;
                USED_NAMES.add(name);
            }
            ResourceLocation glassId = ResourceLocation.fromNamespaceAndPath(
                    CreateColorfulCasing.MODID, name);

            Block glass = new GlassCasingBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS), sourceId);
            event.register(Registries.BLOCK, glassId, () -> glass);
            SOURCE_IDS.put(glass, sourceId);
            ITEMS.add(CreateColorfulCasing.ITEMS.register(name,
                    () -> new GlassCasingItem((GlassCasingBlock) glass, new Item.Properties())));
        }
        CreateColorfulCasing.LOGGER.info("[DynamicCasings] 共注册 {} 个玻璃机壳", SOURCE_IDS.size());
    }

    // ---------------- 扫描 ----------------

    /** 机壳贴图是否完全不透明（过滤照明机壳，保留终末这类发光但不透明的机壳）。 */
    private static boolean textureOpaque(ResourceLocation blockId) {
        java.nio.file.Path png = findResource(blockId.getNamespace(),
                "assets/" + blockId.getNamespace() + "/textures/block/"
                        + blockId.getPath() + ".png");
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

    private static java.nio.file.Path findResource(String namespace, String path) {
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
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ns, path);
        if (textureOpaque(id)) {
            ids.add(id);
        } else {
            CreateColorfulCasing.LOGGER.debug("[DynamicCasings] 跳过半透明机壳: {}", id);
        }
    }
}
