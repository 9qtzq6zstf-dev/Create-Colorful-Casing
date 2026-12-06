package com.gallium0202.createcolorfulcasing.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 拼图集时把「机壳纹理」按蒙版覆盖到「玻璃纹理」上，产出合成 sprite。
 *
 * <p>蒙版规则：红色像素 = 从机壳纹理复制，透明像素 = 保留玻璃。</p>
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
    private static final ResourceLocation MASK_CONNECTED =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "textures/mask/casing_connected.png");

    @Override
    public void run(ResourceManager manager, Output output) {
        CornerConfig.reload();
        var casings = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.SOURCE_CASINGS;
        CreateColorfulCasing.LOGGER.info("[CasingSampler] SpriteSource 开始: 机壳 {}", casings.size());
        int added = 0;
        for (var entry : casings.entrySet()) {
            Block glass = entry.getKey();
            Block source = entry.getValue();
            CasingFaces faces = CasingFaces.resolve(source);

            for (String label : faces.labels()) {
                ResourceLocation tex = faces.groups.get(label);
                if (tex == null) {
                    continue;
                }
                int[] cornerSizes = CornerConfig.sizes(glass, label);

                NativeImage plain = compose(manager, GLASS_PLAIN,
                        png(tex, ""), buildMask(manager, cornerSizes, false));
                if (plain != null) {
                    addSprite(output, CasingSprites.plain(source, label), plain);
                    added++;
                }

                NativeImage connected = compose(manager, GLASS_CONNECTED,
                        png(tex, "_connected"), buildMask(manager, cornerSizes, true));
                if (connected != null) {
                    addSprite(output, CasingSprites.connected(source, label), connected);
                    added++;
                }
            }
        }
        CreateColorfulCasing.LOGGER.info("[CasingSampler] SpriteSource 结束: 添加 {} 张", added);
    }

    /** 源贴图 -> textures/block/xxx.png */
    private static ResourceLocation png(ResourceLocation texture, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(texture.getNamespace(),
                "textures/" + texture.getPath() + suffix + ".png");
    }

    /** 3px 边环 ∪ 四个角蒙版（N>3 时读取）。 */
    private static NativeImage buildMask(ResourceManager manager, int[] sizes, boolean connected) {
        NativeImage mask = read(manager, connected ? MASK_CONNECTED : MASK_PLAIN);
        if (mask == null) {
            return null;
        }
        String[] names = {"tl", "tr", "bl", "br"};
        for (int i = 0; i < 4; i++) {
            int n = sizes[i];
            if (n <= 3) {
                continue;
            }
            ResourceLocation corner = ResourceLocation.fromNamespaceAndPath(
                    CreateColorfulCasing.MODID,
                    "textures/mask/edge/" + names[i] + "/" + n
                            + (connected ? "_connected.png" : ".png"));
            NativeImage overlay = read(manager, corner);
            if (overlay == null) {
                continue;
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
            overlay.close();
        }
        return mask;
    }

    private static void addSprite(Output output, ResourceLocation name, NativeImage image) {
        final int width = image.getWidth();
        final int height = image.getHeight();
        output.add(name, loader -> new SpriteContents(name, new FrameSize(width, height),
                image, ResourceMetadata.EMPTY));
    }

    private static ResourceLocation texture(ResourceLocation blockId, String suffix) {
        return ResourceLocation.fromNamespaceAndPath(blockId.getNamespace(),
                "textures/block/" + blockId.getPath() + suffix + ".png");
    }

    /** 把 source 中蒙版为红的像素复制到 base 上。 */
    private static NativeImage compose(ResourceManager manager,
                                       ResourceLocation baseId,
                                       ResourceLocation sourceId,
                                       NativeImage mask) {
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
        try {
            NativeImage out = new NativeImage(base.getWidth(), base.getHeight(), false);
            out.copyFrom(base);
            int w = Math.min(out.getWidth(), source.getWidth());
            int h = Math.min(out.getHeight(), source.getHeight());
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int maskPixel = mask.getPixelRGBA(x % mask.getWidth(), y % mask.getHeight());
                    if ((maskPixel & 0xFF000000) != 0) {
                        out.setPixelRGBA(x, y, source.getPixelRGBA(x, y));
                    }
                }
            }
            return out;
        } finally {
            closeQuietly(base);
            closeQuietly(source);
            closeQuietly(mask);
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
