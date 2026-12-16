package com.gallium0202.createcolorfulcasing.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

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

    private static final ResourceLocation GLASS_PLAIN =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "textures/block/glass.png");
    private static final ResourceLocation GLASS_CONNECTED =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "textures/block/glass_connected.png");
    private static final ResourceLocation MASK_PLAIN =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "textures/mask/casing.png");
    private static final ResourceLocation ENCASED_SIDE_BASE =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                    "textures/block/glass_encased_cogwheel_side.png");
    private static final ResourceLocation ENCASED_SIDE_BASE_CONNECTED =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                    "textures/block/glass_encased_cogwheel_side_connected.png");
    private static final ResourceLocation ENCASED_SIDE_MASK =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                    "textures/mask/encased_cogwheel_side.png");
    private static final ResourceLocation ENCASED_SIDE_MASK_CONNECTED =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                    "textures/mask/encased_cogwheel_side_connected.png");
    private static final ResourceLocation MASK_CONNECTED =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "textures/mask/casing_connected.png");

    @Override
    public void run(ResourceManager manager, Output output) {
        CreativeTabRenderer.loadBanners(manager);
        CornerConfig.reload();
        int added = 0;
        for (var entry : DynamicCasings.activeSources().entrySet()) {
            Block glassBlock = entry.getKey();
            Block source = entry.getValue();
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                    DynamicCasings.style(glassBlock);
            CasingFaces faces = CasingFaces.resolve(source);

            for (String label : faces.labels()) {
                ResourceLocation tex = faces.groups.get(label);
                if (tex == null) {
                    continue;
                }
                int[] outerSizes = CornerConfig.outer(glassBlock, label);
                int[] innerSizes = CornerConfig.inner(glassBlock, label);

                NativeImage plain = compose(manager,
                        styleTexture(style, false), png(tex, ""),
                        buildMask(manager, outerSizes, innerSizes, false));
                if (plain != null) {
                    addSprite(output, CasingSprites.plain(source, label, style), plain);
                    added++;
                }

                ResourceLocation connectedSource = png(tex, "_connected");
                if (manager.getResource(connectedSource).isEmpty()) {
                    connectedSource = png(tex, "");
                }
                NativeImage connected = compose(manager,
                        styleTexture(style, true), connectedSource,
                        buildMask(manager, outerSizes, innerSizes, true));
                if (connected != null) {
                    addSprite(output, CasingSprites.connected(source, label, style), connected);
                    added++;
                }
            }
        }
        CreateColorfulCasing.LOGGER.info("[CasingSampler] SpriteSource 结束: 添加 {} 张", added);
    }

    private static ResourceLocation styleTexture(
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style, boolean connected) {
        return ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                "textures/block/" + (connected ? style.connectedTexture() : style.plainTexture()));
    }

    private static void addSprite(Output output, ResourceLocation name, NativeImage image) {
        final int width = image.getWidth();
        final int height = image.getHeight();
        output.add(name, loader -> new SpriteContents(name, new FrameSize(width, height),
                image, ResourceMetadata.EMPTY));
    }

    private static ResourceLocation png(ResourceLocation texture, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(texture.getNamespace(),
                "textures/" + texture.getPath() + suffix + ".png");
    }

    private static NativeImage compose(ResourceManager manager, ResourceLocation baseId,
                                       ResourceLocation sourceId, NativeImage mask) {
        if (manager.getResource(sourceId).isEmpty() || mask == null) {
            closeQuietly(mask);
            return null;
        }
        NativeImage base = read(manager, baseId);
        NativeImage source = read(manager, sourceId);
        if (base == null || source == null) {
            closeQuietly(base);
            closeQuietly(source);
            closeQuietly(mask);
            return null;
        }
        NativeImage out = new NativeImage(base.getWidth(), base.getHeight(), false);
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
        closeQuietly(base);
        closeQuietly(source);
        closeQuietly(mask);
        return out;
    }

    /** 3px 边环 ∪ outer 外角蒙版 ∪ inner 内角蒙版（N>3 时读取）。 */
    private static NativeImage buildMask(ResourceManager manager, int[] outerSizes,
                                         int[] innerSizes, boolean connected) {
        NativeImage base = read(manager, connected ? MASK_CONNECTED : MASK_PLAIN);
        NativeImage mask = read(manager, connected ? MASK_CONNECTED : MASK_PLAIN);
        if (base == null || mask == null) {
            if (base != null) base.close();
            if (mask != null) mask.close();
            return null;
        }
        String[] names = {"tl", "tr", "bl", "br"};
        for (int i = 0; i < 4; i++) {
            applyCorner(manager, mask, base, names[i], outerSizes[i], connected, true);
            applyCorner(manager, mask, base, names[i], innerSizes[i], connected, false);
        }
        base.close();
        return mask;
    }

    private static void applyCorner(ResourceManager manager, NativeImage mask, NativeImage base,
                                    String name, int n, boolean connected, boolean outer) {
        if (n <= 3) {
            return;
        }
        ResourceLocation corner = ResourceLocation.fromNamespaceAndPath(
                CreateColorfulCasing.MODID,
                "textures/mask/edge/" + name + "/" + n
                        + (connected ? "_connected.png" : ".png"));
        NativeImage overlay = read(manager, corner);
        if (overlay == null) {
            return;
        }
        int w = Math.min(mask.getWidth(), overlay.getWidth());
        int h = Math.min(mask.getHeight(), overlay.getHeight());
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((overlay.getPixelRGBA(x, y) & 0xFF000000) == 0) {
                    continue;
                }
                // outer 控制外角整体；inner 只补基础镂空区内的内角，避免两组配置互相覆盖。
                if (!outer && (base.getPixelRGBA(x, y) & 0xFF000000) != 0) {
                    continue;
                }
                mask.setPixelRGBA(x, y, 0xFFFF0000);
            }
        }
        overlay.close();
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

    private static void closeQuietly(NativeImage image) {
        if (image != null) {
            image.close();
        }
    }

    @Override
    public SpriteSourceType type() {
        return TYPE;
    }
}
