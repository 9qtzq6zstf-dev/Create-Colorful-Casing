package com.gallium0202.createcolorfulcasing.client;

import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** 两侧均按实际玻璃外观判断连接，世界中的附属方块保持原样。 */
final class GlassCTModel extends CTModel {
    GlassCTModel(BakedModel model, ConnectedTextureBehaviour behaviour) {
        super(model, behaviour);
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world,
            BlockPos pos, BlockState state, ModelData data) {
        return super.gatherModelData(builder, world, pos, state, data);
    }
}
