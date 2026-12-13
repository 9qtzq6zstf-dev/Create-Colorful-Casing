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
            CasingFaces faces = CasingFaces.resolve(source);

            // 套壳齿轮侧面：来源机壳自己的 encased_cogwheel_side 贴图
            // 侧面采样：来源机壳自己的 encased_cogwheel_side[/_connected]
            ResourceLocation sideTex = EncasedTextures.side(source, false);
            ResourceLocation sideConnectedTex = EncasedTextures.side(source, true);
            if (sideTex == null) {
                sideTex = faces.groups.get("all");
                if (sideTex == null && !faces.groups.isEmpty()) {
                    sideTex = faces.groups.values().iterator().next();
                }
            }
            if (sideConnectedTex == null) {
                sideConnectedTex = sideTex;
            }
            if (sideConnectedTex != null && manager.getResource(png(sideConnectedTex, "")).isEmpty()) {
                sideConnectedTex = sideTex;
            }
            NativeImage sideMask = read(manager, ENCASED_SIDE_MASK);
            if (sideTex != null && sideMask != null) {
                NativeImage side = compose(manager, ENCASED_SIDE_BASE, png(sideTex, ""), sideMask);
                if (side != null) {
                    addSprite(output, CasingSprites.encasedSide(source), side);
                    added++;
                }
            } else {
                closeQuietly(sideMask);
            }
            NativeImage sideMaskConnected = read(manager, ENCASED_SIDE_MASK_CONNECTED);
            if (sideConnectedTex != null && sideMaskConnected != null) {
                NativeImage sideConnected = compose(manager, ENCASED_SIDE_BASE_CONNECTED,
                        png(sideConnectedTex, ""), sideMaskConnected);
                if (sideConnected != null) {
                    addSprite(output, CasingSprites.encasedSideConnected(source), sideConnected);
                    added++;
                }
            } else {
                closeQuietly(sideMaskConnected);
            }

            for (String label : faces.labels()) {
                ResourceLocation tex = faces.groups.get(label);
                if (tex == null) {
                    continue;
                }
                int[] sizes = CornerConfig.sizes(glassBlock, label);

                NativeImage plain = compose(manager, GLASS_PLAIN, png(tex, ""),
                        buildMask(manager, sizes, false));
                if (plain != null) {
                    addSprite(output, CasingSprites.plain(source, label), plain);
                    added++;
                }

                ResourceLocation connectedSource = png(tex, "_connected");
                if (manager.getResource(connectedSource).isEmpty()) {
                    connectedSource = png(tex, "");
                }
                NativeImage connected = compose(manager, GLASS_CONNECTED, connectedSource,
                        buildMask(manager, sizes, true));
                if (connected != null) {
                    addSprite(output, CasingSprites.connected(source, label), connected);
                    added++;
                }
            }
        }
        CreateColorfulCasing.LOGGER.info("[CasingSampler] SpriteSource 结束: 添加 {} 张", added);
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

    /** 3px 边环 ∪ 四角蒙版（N>3 时读取）。 */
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
