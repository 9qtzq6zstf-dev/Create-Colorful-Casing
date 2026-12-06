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
        StringBuilder en = new StringBuilder("{\n");
        StringBuilder zh = new StringBuilder("{\n");
        boolean first = true;

        for (Map.Entry<Block, Block> entry : DynamicCasings.SOURCE_CASINGS.entrySet()) {
            Block glass = entry.getKey();
            Block source = entry.getValue();
            String name = BuiltInRegistries.BLOCK.getKey(glass).getPath();
            ResourceLocation plain = CasingSprites.plain(source);

            put(map, "blockstates/" + name + ".json",
                    "{\n  \"variants\": {\"\": {\"model\": \""
                            + CreateColorfulCasing.MODID + ":block/" + name + "\"}}\n}\n");
            put(map, "models/block/" + name + ".json",
                    "{\n  \"parent\": \"minecraft:block/cube_all\",\n"
                            + "  \"render_type\": \"minecraft:translucent\",\n"
                            + "  \"textures\": {\"all\": \"" + plain + "\"}\n}\n");
            put(map, "models/item/" + name + ".json",
                    "{\n  \"parent\": \"" + CreateColorfulCasing.MODID + ":block/" + name + "\"\n}\n");

            String english = prettify(BuiltInRegistries.BLOCK.getKey(source).getPath().replace("_casing", ""))
                    + " Glass Casing";
            String chinese = "玻璃机壳（" + english + "）";
            if (!first) {
                en.append(",\n");
                zh.append(",\n");
            }
            first = false;
            en.append("  \"block.").append(CreateColorfulCasing.MODID).append(".").append(name)
                    .append("\": \"").append(english).append("\"");
            zh.append("  \"block.").append(CreateColorfulCasing.MODID).append(".").append(name)
                    .append("\": \"").append(chinese).append("\"");
        }
        en.append("\n}\n");
        zh.append("\n}\n");
        put(map, "lang/en_us.json", en.toString());
        put(map, "lang/zh_cn.json", zh.toString());
        return map;
    }

    private static Map<ResourceLocation, byte[]> buildData() {
        Map<ResourceLocation, byte[]> map = new LinkedHashMap<>();
        for (Block glass : DynamicCasings.SOURCE_CASINGS.keySet()) {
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

    private static String prettify(String text) {
        StringBuilder out = new StringBuilder();
        for (String part : text.split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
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
