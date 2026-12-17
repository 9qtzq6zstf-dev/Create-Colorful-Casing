package com.gallium0202.createcolorfulcasing.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 拼图集时把机壳纹理按蒙版覆盖到玻璃底图上。
 * plain 用 glass.png，connected 用 glass_connected.png。
 */
@OnlyIn(Dist.CLIENT)
public class CasingGlassSpriteSource implements SpriteSource {
    public static final MapCodec<CasingGlassSpriteSource> CODEC =
            MapCodec.unit(CasingGlassSpriteSource::new);
    public static final SpriteSourceType TYPE = new SpriteSourceType(CODEC);

    private static final ResourceLocation MASK_PLAIN =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "textures/mask/casing.png");
    private static final ResourceLocation MASK_CONNECTED =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "textures/mask/casing_connected.png");

    @Override
    public void run(ResourceManager manager, Output output) {
        CreativeTabRenderer.loadBanners(manager);
        CornerConfig.reload();
        int added = 0;
        try (ImageCache images = new ImageCache(manager)) {
            added = generate(manager, output, images);
        }
        CreateColorfulCasing.LOGGER.info("[CasingSampler] SpriteSource 结束: 添加 {} 张", added);
    }

    private static int generate(ResourceManager manager, Output output, ImageCache images) {
        int added = 0;
        Map<Block, CasingFaces> sourceFaces = new IdentityHashMap<>();
        for (var entry : DynamicCasings.activeSources().entrySet()) {
            Block glassBlock = entry.getKey();
            Block source = entry.getValue();
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                    DynamicCasings.style(glassBlock);
            CasingFaces faces = sourceFaces.computeIfAbsent(source, CasingFaces::resolve);

            for (String label : faces.labels()) {
                ResourceLocation tex = faces.groups.get(label);
                if (tex == null) {
                    continue;
                }
                int[] outerSizes = CornerConfig.outer(glassBlock, label);
                int[] innerSizes = CornerConfig.inner(glassBlock, label);

                NativeImage plain = compose(images,
                        styleTexture(style, false), png(tex, ""),
                        images.mask(outerSizes, innerSizes, false));
                if (plain != null) {
                    addSprite(output, CasingSprites.plain(source, label, style), plain);
                    added++;
                }

                ResourceLocation connectedSource = png(tex, "_connected");
                if (manager.getResource(connectedSource).isEmpty()) {
                    connectedSource = png(tex, "");
                }
                NativeImage connected = compose(images,
                        styleTexture(style, true), connectedSource,
                        images.mask(outerSizes, innerSizes, true));
                if (connected != null) {
                    addSprite(output, CasingSprites.connected(source, label, style), connected);
                    added++;
                }

                if (style.glow()) {
                    for (int color = 1; color <= 16; color++) {
                        NativeImage colorPlain = compose(images,
                                nixieColorTexture(color, false), png(tex, ""),
                                images.mask(outerSizes, innerSizes, false));
                        if (colorPlain != null) {
                            addSprite(output, CasingSprites.glowColor(source, label, color, false), colorPlain);
                            added++;
                        }
                        NativeImage colorConnected = compose(images,
                                nixieColorTexture(color, true), connectedSource,
                                images.mask(outerSizes, innerSizes, true));
                        if (colorConnected != null) {
                            addSprite(output, CasingSprites.glowColor(source, label, color, true), colorConnected);
                            added++;
                        }
                    }
                }
            }
        }
        return added;
    }

    private static ResourceLocation styleTexture(
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style, boolean connected) {
        return ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                "textures/block/" + (connected ? style.connectedTexture() : style.plainTexture()));
    }

    private static ResourceLocation nixieColorTexture(int color, boolean connected) {
        net.minecraft.world.item.DyeColor dye = net.minecraft.world.item.DyeColor.byId(color - 1);
        return ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                "textures/block/nixie/" + dye.getName()
                        + (connected ? "_glass_connected.png" : "_glass.png"));
    }

    private static void addSprite(Output output, ResourceLocation name, NativeImage image) {
        final int width = image.getWidth();
        final int height = image.getHeight();
        SpriteSupplier supplier = new SpriteSupplier() {
            private NativeImage pending = image;

            @Override
            public synchronized SpriteContents apply(
                    net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader loader) {
                if (pending == null) {
                    return null;
                }
                NativeImage owned = pending;
                pending = null;
                try {
                    // 构造成功后由 SpriteContents 接管；discard 不再关闭该图片。
                    return new SpriteContents(name, new FrameSize(width, height), owned, ResourceMetadata.EMPTY);
                } catch (RuntimeException | Error e) {
                    owned.close();
                    throw e;
                }
            }

            @Override
            public synchronized void discard() {
                if (pending != null) {
                    pending.close();
                    pending = null;
                }
            }
        };
        try {
            output.add(name, supplier);
        } catch (RuntimeException | Error e) {
            supplier.discard();
            throw e;
        }
    }

    private static ResourceLocation png(ResourceLocation texture, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(texture.getNamespace(),
                "textures/" + texture.getPath() + suffix + ".png");
    }

    private static NativeImage compose(ImageCache images, ResourceLocation baseId,
                                        ResourceLocation sourceId, NativeImage mask) {
        if (mask == null) {
            return null;
        }
        NativeImage base = images.read(baseId);
        NativeImage source = images.read(sourceId);
        if (base == null || source == null) {
            return null;
        }
        NativeImage out = new NativeImage(base.getWidth(), base.getHeight(), false);
        try {
            out.copyFrom(base);
            int w = out.getWidth();
            int h = out.getHeight();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if ((mask.getPixelRGBA(x % mask.getWidth(), y % mask.getHeight()) & 0xFF000000) != 0) {
                        out.setPixelRGBA(x, y, source.getPixelRGBA(
                                x % source.getWidth(), y % source.getHeight()));
                    }
                }
            }
            return out;
        } catch (RuntimeException | Error e) {
            out.close();
            throw e;
        }
    }

    /** 3px 边环 ∪ 独立的 outer 外凸角蒙版 ∪ inner 内凹角蒙版（N>3 时读取）。 */
    private static NativeImage buildMask(ImageCache images, int[] outerSizes,
                                         int[] innerSizes, boolean connected) {
        NativeImage base = images.read(connected ? MASK_CONNECTED : MASK_PLAIN);
        if (base == null) {
            return null;
        }
        // 角覆盖会修改蒙版，只修改独立副本，不修改共享的 PNG 输入。
        NativeImage mask = new NativeImage(base.getWidth(), base.getHeight(), false);
        try {
            mask.copyFrom(base);
            String[] names = {"tl", "tr", "bl", "br"};
            for (int i = 0; i < 4; i++) {
                applyCorner(images, mask, names[i], outerSizes[i], connected, true);
                applyCorner(images, mask, names[i], innerSizes[i], connected, false);
            }
            return mask;
        } catch (RuntimeException | Error e) {
            mask.close();
            throw e;
        }
    }

    private static void applyCorner(ImageCache images, NativeImage mask,
                                    String name, int n, boolean connected, boolean outer) {
        if (n <= 3) {
            return;
        }
        ResourceLocation corner = ResourceLocation.fromNamespaceAndPath(
                CreateColorfulCasing.MODID,
                "textures/mask/edge/" + name + "/" + n
                        + (connected ? "_connected_" : "_")
                        + (outer ? "outer.png" : "inner.png"));
        NativeImage overlay = images.read(corner);
        if (overlay == null) {
            return;
        }
        int w = Math.min(mask.getWidth(), overlay.getWidth());
        int h = Math.min(mask.getHeight(), overlay.getHeight());
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((overlay.getPixelRGBA(x, y) & 0xFF000000) != 0) {
                    mask.setPixelRGBA(x, y, 0xFFFF0000);
                }
            }
        }
    }

    private static NativeImage read(ResourceManager manager, ResourceLocation id) {
        Optional<Resource> resource = manager.getResource(id);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream stream = resource.get().open()) {
            return NativeImage.read(stream);
        } catch (IOException e) {
            CreateColorfulCasing.LOGGER.warn("[CasingSampler] 读取贴图失败: {}", id, e);
            return null;
        }
    }

    /** 一次 run 独占；只读输入和合成蒙版由此处释放，输出不放进缓存。 */
    private static final class ImageCache implements AutoCloseable {
        private record MaskKey(List<Integer> outer, List<Integer> inner, boolean connected) {}

        private final ResourceManager manager;
        private final Map<ResourceLocation, Optional<NativeImage>> decoded = new HashMap<>();
        private final Map<MaskKey, Optional<NativeImage>> masks = new HashMap<>();

        ImageCache(ResourceManager manager) {
            this.manager = manager;
        }

        NativeImage read(ResourceLocation id) {
            Optional<NativeImage> cached = decoded.get(id);
            if (cached != null) {
                return cached.orElse(null);
            }
            NativeImage image = CasingGlassSpriteSource.read(manager, id);
            decoded.put(id, Optional.ofNullable(image));
            return image;
        }

        NativeImage mask(int[] outer, int[] inner, boolean connected) {
            // 按值复制键，不持有可能被配置重载修改的数组。
            MaskKey key = new MaskKey(java.util.Arrays.stream(outer).boxed().toList(),
                    java.util.Arrays.stream(inner).boxed().toList(), connected);
            Optional<NativeImage> cached = masks.get(key);
            if (cached != null) {
                return cached.orElse(null);
            }
            return masks.computeIfAbsent(key,
                    ignored -> Optional.ofNullable(buildMask(this, outer, inner, connected))).orElse(null);
        }

        @Override
        public void close() {
            masks.values().forEach(image -> image.ifPresent(NativeImage::close));
            decoded.values().forEach(image -> image.ifPresent(NativeImage::close));
            masks.clear();
            decoded.clear();
        }
    }

    @Override
    public SpriteSourceType type() {
        return TYPE;
    }
}
