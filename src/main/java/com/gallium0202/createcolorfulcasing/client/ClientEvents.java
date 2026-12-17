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

    public static void onModifyBakingResult(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event) {
        CasingSourceCache sources = new CasingSourceCache();
        for (var variant : com.gallium0202.createcolorfulcasing.registry.EncasingVariants.all()) {
            if (!variant.pipe()) {
                continue;
            }
            var source = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.source(variant.glass());
            var label = sources.faces(source).group(net.minecraft.core.Direction.UP);
            var style = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.style(variant.glass());
            var shift = com.simibubi.create.foundation.block.connected.CTSpriteShifter.getCT(
                    com.simibubi.create.foundation.block.connected.AllCTTypes.OMNIDIRECTIONAL,
                    CasingSprites.plain(source, label, style), CasingSprites.connected(source, label, style));
            com.simibubi.create.CreateClient.CASING_CONNECTIVITY.make(variant.block(), shift,
                    (state, face) -> variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.GLASS_PIPE
                            ? state.getValue(com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock.AXIS) != face.getAxis()
                            : !state.getValue(com.simibubi.create.content.fluids.pipes.EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(face)));
            var pipeBehaviour = style.glow()
                    ? new GlowColorCT.Encased(GlowColorCT.casingShifts(source, label))
                    : new com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour(shift);
            for (var state : variant.block().getStateDefinition().getPossibleStates()) {
                var location = net.minecraft.client.renderer.block.BlockModelShaper.stateToModelLocation(state);
                event.getModels().computeIfPresent(location, (key, model) -> new VisiblePipeModel(
                        new GlassCTModel(model, pipeBehaviour)));
            }
        }
        // 原版与附属动力部件使用同一 CT 绑定流程，各自包装自己的烘焙模型。
        for (var variant : com.gallium0202.createcolorfulcasing.registry.EncasedVariants.all()) {
            var block = variant.block();
            var source = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.source(variant.glass());
            var style = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.style(variant.glass());
            var label = sources.faces(source).group(net.minecraft.core.Direction.UP);
            var shift = com.simibubi.create.foundation.block.connected.CTSpriteShifter.getCT(
                    com.simibubi.create.foundation.block.connected.AllCTTypes.OMNIDIRECTIONAL,
                    CasingSprites.plain(source, label, style),
                    CasingSprites.connected(source, label, style));
            com.simibubi.create.CreateClient.CASING_CONNECTIVITY.make(block, shift,
                    (state, face) -> com.gallium0202.createcolorfulcasing.registry.EncasedFaces.isFullFace(state, face));
            com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour behaviour;
            if (style.glow()) {
                var casingShifts = GlowColorCT.casingShifts(source, label);
                behaviour = switch (variant.kind()) {
                    case SHAFT -> new GlowColorCT.Encased(casingShifts);
                    case COGWHEEL -> {
                        var sideV = com.simibubi.create.foundation.block.connected.CTSpriteShifter.getCT(
                                com.simibubi.create.foundation.block.connected.AllCTTypes.VERTICAL,
                                sources.side(source), sources.connectedSide(source));
                        var sideH = com.simibubi.create.foundation.block.connected.CTSpriteShifter.getCT(
                                com.simibubi.create.foundation.block.connected.AllCTTypes.HORIZONTAL,
                                sources.side(source), sources.connectedSide(source));
                        yield new GlowColorCT.Cog(casingShifts,
                                net.createmod.catnip.data.Couple.create(sideV, sideH), false);
                    }
                    case LARGE_COGWHEEL -> new GlowColorCT.Cog(casingShifts, null, true);
                };
            } else {
                behaviour = switch (variant.kind()) {
                    case SHAFT -> new com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour(shift);
                    case COGWHEEL -> {
                        var sideV = com.simibubi.create.foundation.block.connected.CTSpriteShifter.getCT(
                                com.simibubi.create.foundation.block.connected.AllCTTypes.VERTICAL,
                                sources.side(source), sources.connectedSide(source));
                        var sideH = com.simibubi.create.foundation.block.connected.CTSpriteShifter.getCT(
                                com.simibubi.create.foundation.block.connected.AllCTTypes.HORIZONTAL,
                                sources.side(source), sources.connectedSide(source));
                        yield new com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour(
                                shift, net.createmod.catnip.data.Couple.create(sideV, sideH));
                    }
                    case LARGE_COGWHEEL -> new com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour(shift);
                };
            }
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var location = net.minecraft.client.renderer.block.BlockModelShaper.stateToModelLocation(state);
                event.getModels().computeIfPresent(location, (key, model) -> new GlassCTModel(model, behaviour));
            }
        }
    }

    public static void registerRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(com.gallium0202.createcolorfulcasing.registry.AddonKineticVariants.type(),
                AddonKineticRenderer::new);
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
                var expected = CasingSprites.plain(source, label,
                        com.gallium0202.createcolorfulcasing.registry.DynamicCasings.style(block));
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
        var knownSources = new java.util.HashSet<>(
                com.gallium0202.createcolorfulcasing.registry.DynamicCasings.SOURCE_IDS.values());
        for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            if (!(block instanceof com.simibubi.create.content.decoration.encasing.CasingBlock)) {
                continue;
            }
            var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
            if (knownSources.contains(key)) {
                continue;
            }
            String path = key.getPath().toLowerCase(java.util.Locale.ROOT);
            boolean glassLike = path.contains("glass") || path.contains("crystal")
                    || path.contains("prismatic")
                    || !com.gallium0202.createcolorfulcasing.registry.DynamicCasings
                            .textureOpaque(key);
            if (!glassLike) {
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
