package com.gallium0202.createcolorfulcasing.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * 内存资源包：为动态注册的玻璃机壳现生成 blockstate / model / 战利品表 JSON，
 * 不写入 mod 的资源文件夹。
 */
@OnlyIn(Dist.CLIENT)
public final class DynamicCasingPack {
    private static final String PACK_ID = "create_colorful_casing:dynamic";

    private DynamicCasingPack() {
    }

    public static void register(AddPackFindersEvent event) {
        PackType type = event.getPackType();
        if (type != PackType.CLIENT_RESOURCES && type != PackType.SERVER_DATA) {
            return;
        }
        Map<ResourceLocation, byte[]> resources = type == PackType.CLIENT_RESOURCES
                ? buildAssets() : buildData();
        if (resources.isEmpty()) {
            return;
        }

        int format = SharedConstants.getCurrentVersion().getPackVersion(type);
        byte[] meta = ("{\"pack\":{\"pack_format\":" + format
                + ",\"description\":\"Create: Colorful Casing generated resources\"}}")
                .getBytes(StandardCharsets.UTF_8);

        PackLocationInfo location = new PackLocationInfo(PACK_ID + "_" + (type == PackType.CLIENT_RESOURCES ? "assets" : "data"),
                Component.literal("Create: Colorful Casing (generated)"),
                PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo info) {
                return new DynamicPack(info, resources, meta, format);
            }

            @Override
            public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                return new DynamicPack(info, resources, meta, format);
            }
        };

        Pack pack = Pack.readMetaAndCreate(location, supplier, type,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack == null) {
            CreateColorfulCasing.LOGGER.error("[DynamicCasingPack] 创建资源包失败 ({})", type);
            return;
        }
        event.addRepositorySource(consumer -> consumer.accept(pack));
        CreateColorfulCasing.LOGGER.info("[DynamicCasingPack] 已注入 {} 个资源 ({})",
                resources.size(), type);
    }

    private static Map<ResourceLocation, byte[]> buildAssets() {
        Map<ResourceLocation, byte[]> map = new LinkedHashMap<>();

        for (Block glass : DynamicCasings.SOURCE_IDS.keySet()) {
            String name = BuiltInRegistries.BLOCK.getKey(glass).getPath();
            if (!DynamicCasings.isActive(glass)) {
                put(map, "blockstates/" + name + ".json",
                        "{\n  \"variants\": {\"\": {\"model\": \"minecraft:block/air\"}}\n}\n");
                put(map, "models/item/" + name + ".json",
                        "{\n  \"parent\": \"minecraft:block/air\"\n}\n");
                CreateColorfulCasing.LOGGER.warn("[DynamicCasings] 跳过机壳 {}（源方块不存在或已隐藏）",
                        DynamicCasings.sourceId(glass));
                continue;
            }
            Block source = DynamicCasings.source(glass);

            put(map, "blockstates/" + name + ".json",
                    "{\n  \"variants\": {\"\": {\"model\": \""
                            + CreateColorfulCasing.MODID + ":block/" + name + "\"}}\n}\n");
            CasingFaces faces = CasingFaces.resolve(source);
            StringBuilder tex = new StringBuilder();
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                if (tex.length() > 0) {
                    tex.append(",\n");
                }
                String label = faces.group(dir);
                tex.append("    \"").append(dir.getName()).append("\": \"")
                        .append(CasingSprites.plain(source, label)).append("\"");
            }
            tex.append(",\n    \"particle\": \"")
                    .append(CasingSprites.plain(source, faces.particleLabel)).append("\"");
            put(map, "models/block/" + name + ".json",
                    "{\n  \"parent\": \"minecraft:block/cube\",\n"
                            + "  \"render_type\": \"minecraft:cutout_mipped\",\n"
                            + "  \"textures\": {\n" + tex + "\n  }\n}\n");

            put(map, "models/item/" + name + ".json",
                    "{\n  \"parent\": \"" + CreateColorfulCasing.MODID + ":block/" + name + "\"\n}\n");

        }
        buildEncased(map);
        putLang(map, "en_us");
        putLang(map, "zh_cn");
        return map;
    }

    /** 为 Create 套壳变体生成资源。 */
    private static void buildEncased(Map<ResourceLocation, byte[]> map) {
        for (com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Variant variant
                : com.gallium0202.createcolorfulcasing.registry.EncasedVariants.all()) {
            String name = variant.path();
            if (!DynamicCasings.isActive(variant.glass())) {
                put(map, "blockstates/" + name + ".json",
                        "{\n  \"variants\": {\"\": {\"model\": \"minecraft:block/air\"}}\n}\n");
                continue;
            }
            Block source = DynamicCasings.source(variant.glass());
            String casing = CasingSprites.plain(source, CasingFaces.resolve(source).group(
                    net.minecraft.core.Direction.UP)).toString();
            String opening = EncasedTextures.gearbox(source).toString();
            String side = (variant.kind()
                    == com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Kind.LARGE_COGWHEEL
                            ? CasingSprites.encasedSideConnected(source)
                            : CasingSprites.encasedSide(source)).toString();
            String ns = CreateColorfulCasing.MODID;
            switch (variant.kind()) {
                case SHAFT -> {
                    StringBuilder shaftStates = new StringBuilder("{\n  \"variants\": {\n");
                    String[] axes = {"x", "y", "z"};
                    boolean first = true;
                    for (String axis : axes) {
                        for (int top = 0; top < 2; top++) {
                            for (int bottom = 0; bottom < 2; bottom++) {
                                if (!first) {
                                    shaftStates.append(",\n");
                                }
                                first = false;
                                String suffix = top == 0
                                        ? (bottom == 0 ? "" : "_b")
                                        : (bottom == 0 ? "_t" : "_tb");
                                shaftStates.append("    \"axis=").append(axis)
                                        .append(",top=").append(top != 0)
                                        .append(",bottom=").append(bottom != 0)
                                        .append("\": {\"model\": \"").append(ns).append(":block/")
                                        .append(name).append(suffix).append("\", \"uvlock\": true");
                                if (axis.equals("x")) {
                                    shaftStates.append(", \"x\": 90, \"y\": 90");
                                } else if (axis.equals("z")) {
                                    shaftStates.append(", \"x\": 90, \"y\": 180");
                                }
                                shaftStates.append("}");
                            }
                        }
                    }
                    shaftStates.append("\n  }\n}\n");
                    put(map, "blockstates/" + name + ".json", shaftStates.toString());
                    put(map, "models/block/" + name + ".json",
                            EncasedModels.buildShaft(casing, opening, false, false));
                    put(map, "models/block/" + name + "_t.json",
                            EncasedModels.buildShaft(casing, opening, true, false));
                    put(map, "models/block/" + name + "_b.json",
                            EncasedModels.buildShaft(casing, opening, false, true));
                    put(map, "models/block/" + name + "_tb.json",
                            EncasedModels.buildShaft(casing, opening, true, true));
                }
                case COGWHEEL, LARGE_COGWHEEL -> {
                    String base = variant.kind()
                            == com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Kind.COGWHEEL
                                    ? "encased_cogwheel/" : "encased_large_cogwheel/";
                    String[] parts = {"block", "block_top", "block_bottom", "block_top_bottom"};
                    String[] suffixes = {"", "_top", "_bottom", "_top_bottom"};
                    for (int i = 0; i < parts.length; i++) {
                        put(map, "models/block/" + name + suffixes[i] + ".json",
                                EncasedModels.build("create_colorful_casing:block/" + base + parts[i], casing, opening, side));
                    }
                    StringBuilder bs = new StringBuilder("{\n  \"variants\": {\n");
                    String[] axes = {"x", "y", "z"};
                    boolean first = true;
                    for (String axis : axes) {
                        for (int top = 0; top < 2; top++) {
                            for (int bottom = 0; bottom < 2; bottom++) {
                                if (!first) {
                                    bs.append(",\n");
                                }
                                first = false;
                                String suffix = top == 0
                                        ? (bottom == 0 ? "" : "_bottom")
                                        : (bottom == 0 ? "_top" : "_top_bottom");
                                bs.append("    \"axis=").append(axis)
                                        .append(",bottom_shaft=").append(bottom != 0)
                                        .append(",top_shaft=").append(top != 0)
                                        .append("\": {\"model\": \"").append(ns).append(":block/")
                                        .append(name).append(suffix).append("\"");
                                if (axis.equals("x")) {
                                    bs.append(", \"x\": 90, \"y\": 90");
                                } else if (axis.equals("z")) {
                                    bs.append(", \"x\": 90, \"y\": 180");
                                }
                                bs.append("}");
                            }
                        }
                    }
                    bs.append("\n  }\n}\n");
                    put(map, "blockstates/" + name + ".json", bs.toString());
                }
            }
            String drop = switch (variant.kind()) {
                case SHAFT -> "create:shaft";
                case COGWHEEL -> "create:cogwheel";
                case LARGE_COGWHEEL -> "create:large_cogwheel";
            };
            put(map, "loot_table/blocks/" + name + ".json",
                    "{\n  \"type\": \"minecraft:block\",\n  \"pools\": [{\n"
                            + "    \"rolls\": 1,\n    \"entries\": [{\"type\": \"minecraft:item\","
                            + " \"name\": \"" + drop + "\"}],\n"
                            + "    \"conditions\": [{\"condition\": \"minecraft:survives_explosion\"}]\n"
                            + "  }]\n}\n");
        }
    }

    /** 合并静态语言文件，并为每个来源模组补 tab_label 翻译键。 */
    private static void putLang(Map<ResourceLocation, byte[]> map, String lang) {
        com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
        try (var in = DynamicCasingPack.class.getResourceAsStream(
                "/assets/create_colorful_casing/lang/" + lang + ".json")) {
            if (in != null) {
                obj = com.google.gson.JsonParser.parseString(
                        new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (Exception ignored) {
            // 静态语言缺失时用空对象
        }
        for (Block glass : DynamicCasings.SOURCE_IDS.keySet()) {
            ResourceLocation sourceId = DynamicCasings.sourceId(glass);
            if (sourceId == null) {
                continue;
            }
            String namespace = sourceId.getNamespace();
            obj.addProperty("item.create_colorful_casing.tab_label." + namespace,
                    displayName(namespace));
        }
        put(map, "lang/" + lang + ".json", obj.toString());
    }

    private static String displayName(String namespace) {
        return net.neoforged.fml.ModList.get().getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(namespace);
    }

    private static Map<ResourceLocation, byte[]> buildData() {
        Map<ResourceLocation, byte[]> map = new LinkedHashMap<>();
        for (Block glass : DynamicCasings.activeSources().keySet()) {
            String name = BuiltInRegistries.BLOCK.getKey(glass).getPath();
            put(map, "loot_table/blocks/" + name + ".json",
                    "{\n  \"type\": \"minecraft:block\",\n  \"pools\": [{\n"
                            + "    \"rolls\": 1,\n    \"entries\": [{\"type\": \"minecraft:item\","
                            + " \"name\": \"" + CreateColorfulCasing.MODID + ":" + name + "\"}],\n"
                            + "    \"conditions\": [{\"condition\": \"minecraft:survives_explosion\"}]\n"
                            + "  }]\n}\n");
        }
        return map;
    }

    private static void put(Map<ResourceLocation, byte[]> map, String path, String json) {
        map.put(ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, path),
                json.getBytes(StandardCharsets.UTF_8));
    }

    private static final class DynamicPack implements PackResources {
        private final PackLocationInfo location;
        private final Map<ResourceLocation, byte[]> resources;
        private final byte[] meta;
        private final int format;

        private DynamicPack(PackLocationInfo location, Map<ResourceLocation, byte[]> resources,
                            byte[] meta, int format) {
            this.location = location;
            this.resources = resources;
            this.meta = meta;
            this.format = format;
        }

        @Override
        public IoSupplier<InputStream> getRootResource(String... elements) {
            if (elements.length == 1 && "pack.mcmeta".equals(elements[0])) {
                return () -> new ByteArrayInputStream(meta);
            }
            return null;
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
            byte[] bytes = resources.get(location);
            return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
        }

        @Override
        public void listResources(PackType type, String namespace, String path,
                                  ResourceOutput output) {
            String prefix = path.isEmpty() ? "" : path + "/";
            resources.forEach((location, bytes) -> {
                if (location.getNamespace().equals(namespace)
                        && location.getPath().startsWith(prefix)) {
                    output.accept(location, () -> new ByteArrayInputStream(bytes));
                }
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return Set.of(CreateColorfulCasing.MODID);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) throws IOException {
            if (deserializer == PackMetadataSection.TYPE) {
                return (T) new PackMetadataSection(
                        Component.literal("Create: Colorful Casing generated resources"), format);
            }
            return null;
        }

        @Override
        public PackLocationInfo location() {
            return location;
        }

        @Override
        public void close() {
        }
    }
}
