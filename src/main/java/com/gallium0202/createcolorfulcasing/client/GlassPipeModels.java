package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.gallium0202.createcolorfulcasing.registry.GlassPipes;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 玻璃外壳使用 CT；端环、接头和支架由 Create 的流体行为提供。 */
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
                    .EncasedCTBehaviour(shift);
            var connectivity = CreateClient.CASING_CONNECTIVITY;
            if (connectivity != null) {
                connectivity.make(variant.normal(), shift, (state, face) ->
                        !state.getValue(com.simibubi.create.content.fluids.pipes.EncasedPipeBlock
                                .FACING_TO_PROPERTY_MAP.get(face)));
                connectivity.make(variant.window(), shift, (state, face) ->
                        state.getValue(com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock.AXIS)
                                != face.getAxis());
            }

            for (Block block : new Block[]{variant.normal(), variant.window()}) {
                net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(block,
                        net.minecraft.client.renderer.RenderType.cutout());
                ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
                CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(key,
                        model -> new VisiblePipeModel(new GlassCTModel(model, behaviour)));
            }
        }
    }

}
