package com.gallium0202.createcolorfulcasing.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.resources.IoSupplier;

/** 内存客户端资源包，只负责暴露已生成字节，不生成模型或翻译。 */
final class GeneratedClientPack implements PackResources {
    private final PackLocationInfo location;
    private final Map<ResourceLocation, byte[]> resources;
    private final byte[] meta;
    private final int format;

    GeneratedClientPack(PackLocationInfo location, Map<ResourceLocation, byte[]> resources,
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
