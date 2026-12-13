package com.gallium0202.createcolorfulcasing.registry;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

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
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** 公共端动态数据包：单人游戏和独立服务端使用相同的掉落表。 */
public final class DynamicDataPack {
    private DynamicDataPack() {
    }

    public static void register(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        Map<ResourceLocation, byte[]> resources = buildData();
        PackLocationInfo location = new PackLocationInfo(
                CreateColorfulCasing.MODID + ":dynamic_data",
                Component.literal("Create: Colorful Casing (generated data)"),
                PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo info) {
                return new DataResources(info, resources);
            }

            @Override
            public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                return new DataResources(info, resources);
            }
        };
        Pack pack = Pack.readMetaAndCreate(location, supplier, PackType.SERVER_DATA,
                new PackSelectionConfig(true, Pack.Position.TOP, true));
        if (pack == null) {
            CreateColorfulCasing.LOGGER.error("[DynamicDataPack] 创建数据包失败");
            return;
        }
        event.addRepositorySource(consumer -> consumer.accept(pack));
    }

    static Map<ResourceLocation, byte[]> buildData() {
        Map<ResourceLocation, byte[]> resources = new LinkedHashMap<>();
        for (var variant : AddonPipeVariants.all()) {
            if (variant.window()) {
                // 玻璃流体管道通常没有独立物品，引用来源掉落表以保留附属颜色和原生掉落。
                var sourceId = BuiltInRegistries.BLOCK.getKey(variant.source());
                String json = "{\"type\":\"minecraft:block\",\"pools\":[{\"rolls\":1,\"entries\":[{"
                        + "\"type\":\"minecraft:loot_table\",\"value\":\"" + sourceId.getNamespace()
                        + ":blocks/" + sourceId.getPath() + "\"}]}]}";
                resources.put(ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                        "loot_table/blocks/" + variant.name() + ".json"), json.getBytes(StandardCharsets.UTF_8));
            } else {
                addLoot(resources, variant.name(), BuiltInRegistries.ITEM.getKey(variant.source().asItem()).toString());
            }
        }
        for (var glass : DynamicCasings.SOURCE_IDS.keySet()) {
            String name = BuiltInRegistries.BLOCK.getKey(glass).getPath();
            addLoot(resources, name, CreateColorfulCasing.MODID + ":" + name);
        }
        for (var variant : EncasedVariants.all()) {
            var addon = AddonKineticVariants.get(variant.block());
            String drop = addon != null ? BuiltInRegistries.ITEM.getKey(addon.source().asItem()).toString()
                    : switch (variant.kind()) {
                case SHAFT -> "create:shaft";
                case COGWHEEL -> "create:cogwheel";
                case LARGE_COGWHEEL -> "create:large_cogwheel";
            };
            addLoot(resources, variant.path(), drop);
        }
        for (var variant : GlassPipes.all()) {
            addLoot(resources, variant.name() + "_glass_encased_pipe", "create:fluid_pipe");
            // Create 的开窗管没有独立物品，拆除后与普通管道一样掉落 fluid_pipe。
            addLoot(resources, variant.name() + "_glass_encased_window_pipe", "create:fluid_pipe");
        }
        return resources;
    }

    private static void addLoot(Map<ResourceLocation, byte[]> resources, String name, String drop) {
        String json = "{\"type\":\"minecraft:block\",\"pools\":[{\"rolls\":1,"
                + "\"entries\":[{\"type\":\"minecraft:item\",\"name\":\"" + drop + "\"}],"
                + "\"conditions\":[{\"condition\":\"minecraft:survives_explosion\"}]}]}";
        resources.put(ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                "loot_table/blocks/" + name + ".json"), json.getBytes(StandardCharsets.UTF_8));
    }

    private record DataResources(PackLocationInfo location,
                                 Map<ResourceLocation, byte[]> resources) implements PackResources {
        private static int format() {
            return SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA);
        }

        @Override
        public IoSupplier<InputStream> getRootResource(String... elements) {
            if (elements.length == 1 && "pack.mcmeta".equals(elements[0])) {
                byte[] meta = ("{\"pack\":{\"pack_format\":" + format()
                        + ",\"description\":\"Create: Colorful Casing generated data\"}}")
                        .getBytes(StandardCharsets.UTF_8);
                return () -> new ByteArrayInputStream(meta);
            }
            return null;
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
            byte[] bytes = type == PackType.SERVER_DATA ? resources.get(id) : null;
            return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
        }

        @Override
        public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
            if (type != PackType.SERVER_DATA) {
                return;
            }
            String prefix = path.isEmpty() ? "" : path + "/";
            resources.forEach((id, bytes) -> {
                if (id.getNamespace().equals(namespace) && id.getPath().startsWith(prefix)) {
                    output.accept(id, () -> new ByteArrayInputStream(bytes));
                }
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return type == PackType.SERVER_DATA ? Set.of(CreateColorfulCasing.MODID) : Set.of();
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) {
            return serializer == PackMetadataSection.TYPE
                    ? (T) new PackMetadataSection(Component.literal("Generated casing data"), format()) : null;
        }

        @Override
        public void close() {
        }
    }
}
