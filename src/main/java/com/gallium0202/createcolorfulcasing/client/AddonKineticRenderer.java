package com.gallium0202.createcolorfulcasing.client;

import com.gallium0202.createcolorfulcasing.registry.AddonKineticVariants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

/** 用临时来源 BE 委托附属的原生 renderer，保留材质；不改世界中的独立变体。 */
final class AddonKineticRenderer implements BlockEntityRenderer<SimpleKineticBlockEntity> {
    AddonKineticRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void render(SimpleKineticBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        var variant = AddonKineticVariants.get(be.getBlockState().getBlock());
        if (variant == null || be.getLevel() == null) {
            return;
        }
        var sourceState = com.gallium0202.createcolorfulcasing.util.BlockStateProperties.copy(
                be.getBlockState(), variant.source().defaultBlockState());
        BlockEntity source = ((net.minecraft.world.level.block.EntityBlock) variant.source())
                .newBlockEntity(be.getBlockPos(), sourceState);
        if (!(source instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity kinetic)) {
            return;
        }
        kinetic.setLevel(be.getLevel());
        kinetic.loadWithComponents(be.saveWithoutMetadata(be.getLevel().registryAccess()), be.getLevel().registryAccess());
        BlockEntityRenderer renderer = net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher()
                .getRenderer(kinetic);
        // Create 的基础 renderer 在 Flywheel 启用时直接返回；此类型不注册 visual，必须走显式后备渲染。
        if (renderer != null && !(renderer instanceof KineticBlockEntityRenderer)) {
            renderer.render(kinetic, partialTick, pose, buffers, light, overlay);
        } else {
            var style = com.gallium0202.createcolorfulcasing.registry.DynamicCasings.style(variant.glass());
            var renderType = style.translucent()
                    ? net.minecraft.client.renderer.RenderType.translucent()
                    : net.minecraft.client.renderer.RenderType.cutoutMipped();
            KineticBlockEntityRenderer.renderRotatingKineticBlock(be, sourceState, pose,
                    buffers.getBuffer(renderType), light);
        }
    }
}
