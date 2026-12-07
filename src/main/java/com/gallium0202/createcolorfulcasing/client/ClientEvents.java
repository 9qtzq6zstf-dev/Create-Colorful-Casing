package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;

@OnlyIn(Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    public static void onClientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(com.gallium0202.createcolorfulcasing.client.BannerConfig::load);
        event.enqueueWork(CasingCT::makeGlassCasingsConnect);
        CasingCT.registerAll();
    }

    /** 烘焙完成后只读校验：合成的 sprite 是否和实际模型对得上。 */
    public static void onBakingCompleted(net.neoforged.neoforge.client.event.ModelEvent.BakingCompleted event) {
        int mismatches = 0;
        int checked = 0;
        for (var block : com.gallium0202.createcolorfulcasing.registry.DynamicCasings.SOURCE_IDS.keySet()) {
            var source = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.source(block);
            if (source == null) {
                continue;
            }
            var faces = CasingFaces.resolve(source);
            var state = block.defaultBlockState();
            var location = net.minecraft.client.renderer.block.BlockModelShaper
                    .stateToModelLocation(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                            .getKey(block), state);
            var model = event.getModels().get(location);
            if (model == null) {
                continue;
            }
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                String label = faces.group(dir);
                var expected = CasingSprites.plain(source, label);
                var quads = model.getQuads(state, dir,
                        net.minecraft.util.RandomSource.create(42),
                        net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
                for (var quad : quads) {
                    checked++;
                    if (!quad.getSprite().contents().name().equals(expected)) {
                        mismatches++;
                        if (mismatches <= 5) {
                            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.warn(
                                    "[校验] {} 的 {} 面贴图不匹配: 期望 {} 实际 {}",
                                    block, dir, expected, quad.getSprite().contents().name());
                        }
                    }
                }
            }
        }
        com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.info(
                "[校验] 模型面贴图检查完成: 共 {} 面, 不匹配 {}", checked, mismatches);

        // 漏扫提示：是 Create 的 CasingBlock，但没有对应玻璃版本
        int missing = 0;
        for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
            String path = key.getPath().toLowerCase(java.util.Locale.ROOT);
            boolean glassLike = path.contains("glass") || path.contains("crystal")
                    || path.contains("prismatic")
                    || !com.gallium0202.createcolorfulcasing.registry.DynamicCasings
                            .textureOpaque(key);
            if (block instanceof com.simibubi.create.content.decoration.encasing.CasingBlock
                    && !glassLike
                    && com.gallium0202.createcolorfulcasing.registry.DynamicCasings.SOURCE_IDS.values()
                            .stream().noneMatch(id -> id.equals(key))) {
                missing++;
                if (missing <= 10) {
                    com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.warn(
                            "[漏扫] 未生成玻璃版本的机壳: {}",
                            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block));
                }
            }
        }
        if (missing > 0) {
            com.gallium0202.createcolorfulcasing.CreateColorfulCasing.LOGGER.warn(
                    "[漏扫] 共 {} 个 CasingBlock 没有玻璃版本", missing);
        }
    }

    public static void registerSpriteSources(RegisterSpriteSourceTypesEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "casing_glass"), CasingGlassSpriteSource.TYPE);
    }

    public static void onAtlasStitched(TextureAtlasStitchedEvent event) {
        if (event.getAtlas().location().equals(TextureAtlas.LOCATION_BLOCKS)) {
            CasingSampler.refreshCache();
        }
    }
}
