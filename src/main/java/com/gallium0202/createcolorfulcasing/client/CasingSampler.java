package com.gallium0202.createcolorfulcasing.client;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.ModTags;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 机壳纹理采样器。
 *
 * <p>负责三件事：</p>
 * <ol>
 *   <li>抗冲突过滤：黑名单 / 命名 / 渲染层三重校验</li>
 *   <li>维护 Block -> 合成 sprite 的静态缓存</li>
 *   <li>提供遍历所有机壳的入口，供 SpriteSource 与创造栏使用</li>
 * </ol>
 *
 * <p>sprite 本身由 {@link CasingGlassSpriteSource} 在拼图集时合成，
 * 这里只做查询与缓存，避免渲染帧内的耗时操作。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class CasingSampler {
    /** 采样结果缓存：渲染时只查表，不重复计算。 */
    public static final Map<Block, TextureAtlasSprite> SPRITE_CACHE = new IdentityHashMap<>();

    private static final Set<Block> CACHED_CASINGS = new LinkedHashSet<>();

    private CasingSampler() {
    }

    // ---------------- 过滤 ----------------
    /**
     * 三重校验：黑名单、命名/接口、渲染层。
     * 全部通过才返回 true。
     */
    public static boolean shouldSample(BlockState state) {
        // 1) 黑名单标签
        if (state.is(ModTags.Blocks.SAMPLING_BLACKLIST)) {
            return false;
        }

        Block block = state.getBlock();

        // 2) 命名与接口：类名或注册名里带玻璃/水晶/棱镜语义的一律拦截
        String className = block.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        if (containsForbidden(className)) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (containsForbidden(id.getPath().toLowerCase(Locale.ROOT))) {
            return false;
        }

        // 3) 渲染层：半透明 / 镂空说明已经是玻璃类，跳过
        //    （NeoForge 1.21.1 没有 IGlassCasing 接口，Create 也没有；
        //      如需扩展，可在此处追加 instanceof 判断）
        RenderType renderType = ItemBlockRenderTypes.getChunkRenderType(state);
        return renderType != RenderType.translucent() && renderType != RenderType.cutout();
    }

    private static boolean containsForbidden(String text) {
        return text.contains("glass") || text.contains("crystal") || text.contains("prismatic");
    }

    // ---------------- 遍历 ----------------
    /** 扫描注册表里所有 "*_casing" 方块，经 {@link #shouldSample} 过滤。 */
    public static List<Block> collectCasingBlocks() {
        List<Block> result = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (CreateColorfulCasing.MODID.equals(id.getNamespace())) {
                continue;
            }
            if (!id.getPath().endsWith("_casing")) {
                continue;
            }
            if (shouldSample(block.defaultBlockState())) {
                result.add(block);
            }
        }
        return result;
    }

    // ---------------- 缓存 ----------------
    /** 渲染时调用：返回该机壳对应的合成 sprite（不存在时返回缺省贴图）。 */
    public static TextureAtlasSprite getSpriteForBlock(BlockState state) {
        Block block = state.getBlock();
        return SPRITE_CACHE.computeIfAbsent(block, b -> {
            Block source = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.SOURCE_CASINGS.get(b);
            if (source == null) {
                return sprite(CasingSprites.plain(b, "all"));
            }
            CasingFaces faces = CasingFaces.resolve(source);
            String label = faces.labels().isEmpty() ? "all" : faces.labels().get(0);
            return sprite(CasingSprites.plain(source, label));
        });
    }

    /** 留给你写入缓存的入口（例如外部采样后手动注册）。 */
    public static void putSprite(Block block, TextureAtlasSprite sprite) {
        SPRITE_CACHE.put(block, sprite);
        CACHED_CASINGS.add(block);
    }

    /** 拼图集完成后刷新缓存。 */
    public static void refreshCache() {
        SPRITE_CACHE.clear();
        CACHED_CASINGS.clear();
        for (Block block : com.gallium0202.createcolorfulcasing.registry.DynamicCasings.SOURCE_CASINGS.keySet()) {
            Block source = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.SOURCE_CASINGS.get(block);
            if (source != null) {
                CasingFaces faces = CasingFaces.resolve(source);
                String label = faces.labels().isEmpty() ? "all" : faces.labels().get(0);
                putSprite(block, sprite(CasingSprites.plain(source, label)));
            }
        }
        CreateColorfulCasing.LOGGER.info("[CasingSampler] 采样机壳数量: {}", SPRITE_CACHE.size());
    }

    /** 当前已缓存的机壳（供创造栏/调试使用）。 */
    public static Set<Block> cachedCasings() {
        return CACHED_CASINGS;
    }

    private static TextureAtlasSprite sprite(ResourceLocation name) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(name);
    }
}
