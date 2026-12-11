package com.gallium0202.createcolorfulcasing.client;

import java.util.ArrayList;
import java.util.List;

import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.gallium0202.createcolorfulcasing.registry.GlassPipes;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** 玻璃包壳管道的 CT 外壳 + 动态裸管模型。 */
@OnlyIn(Dist.CLIENT)
public final class GlassPipeModels {
    private GlassPipeModels() {
    }

    public static void registerAll() {
        for (GlassPipes.Variant variant : GlassPipes.all()) {
            Block source = DynamicCasings.source(variant.glass());
            if (source == null) {
                continue;
            }
            CasingFaces faces = CasingFaces.resolve(source);
            String label = faces.group(Direction.UP);
            ResourceLocation plain = CasingSprites.plain(source, label);
            ResourceLocation connected = CasingSprites.connected(source, label);
            CTSpriteShiftEntry shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL, plain, connected);

            ConnectedTextureBehaviour behaviour = new com.simibubi.create.content.decoration.encasing
                    .EncasedCTBehaviour(shift) {
                @Override
                public CTSpriteShiftEntry getShift(BlockState state, Direction direction,
                                                   TextureAtlasSprite sprite) {
                    if (sprite == null || sprite.contents() == null) {
                        return null;
                    }
                    return sprite.contents().name().equals(plain) ? shift : null;
                }
            };

            var connectivity = CreateClient.CASING_CONNECTIVITY;
            if (connectivity != null) {
                connectivity.make(variant.normal(), shift, (state, face) -> true);
                connectivity.make(variant.window(), shift, (state, face) -> true);
            }

            for (Block block : new Block[]{variant.normal(), variant.window()}) {
                ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
                CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(key,
                        model -> new GlassPipeModel(new CTModel(model, behaviour),
                                variant.glass(), block == variant.window()));
            }
        }
    }

    private static class GlassPipeModel extends BakedModelWrapper<BakedModel> {
        private final Block glass;
        private final boolean window;

        GlassPipeModel(BakedModel base, Block glass, boolean window) {
            super(base);
            this.glass = glass;
            this.window = window;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand,
                                        ModelData data, RenderType renderType) {
            List<BakedQuad> quads = new ArrayList<>(super.getQuads(state, side, rand, data, renderType));
            if (window) {
                return quads;
            }
            GlassPipes.Variant variant = GlassPipes.byGlass(glass);
            if (variant == null) {
                return quads;
            }
            BlockState sourceState = variantSourceState(variant, state);
            if (sourceState == null) {
                return quads;
            }
            BakedModel sourceModel = Minecraft.getInstance().getModelManager()
                    .getBlockModelShaper().getBlockModel(sourceState);
            if (sourceModel != null && sourceModel != this) {
                quads.addAll(sourceModel.getQuads(sourceState, side, rand, ModelData.EMPTY, renderType));
            }
            return quads;
        }

        private BlockState variantSourceState(GlassPipes.Variant variant, BlockState state) {
            Block source = com.simibubi.create.AllBlocks.FLUID_PIPE.get();
            BlockState result = source.defaultBlockState();
            for (Property<?> property : state.getProperties()) {
                if (result.hasProperty(property)) {
                    result = copy(result, state, property);
                }
            }
            return result;
        }

        private static <T extends Comparable<T>> BlockState copy(BlockState target, BlockState from,
                                                                Property<T> property) {
            return target.setValue(property, from.getValue(property));
        }
    }
}
