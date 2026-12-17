package com.gallium0202.createcolorfulcasing;

import com.gallium0202.createcolorfulcasing.client.ClientEvents;
import com.gallium0202.createcolorfulcasing.client.DynamicCasingPack;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = CreateColorfulCasing.MODID, dist = Dist.CLIENT)
public class CreateColorfulCasingClient {
    public CreateColorfulCasingClient(IEventBus modEventBus) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) ->
                        com.gallium0202.createcolorfulcasing.registry.WaxingLookup.invalidate());
        modEventBus.addListener(ClientEvents::onClientSetup);
        modEventBus.addListener(ClientEvents::registerRenderers);
        modEventBus.addListener(ClientEvents::onBakingCompleted);
        modEventBus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, ClientEvents::onModifyBakingResult);
        modEventBus.addListener(DynamicCasingPack::register);
        modEventBus.addListener(ClientEvents::registerSpriteSources);
        modEventBus.addListener(ClientEvents::onAtlasStitched);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                net.neoforged.neoforge.client.event.ContainerScreenEvent.Render.Foreground.class,
                com.gallium0202.createcolorfulcasing.client.CreativeTabRenderer::onRender);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.client.CreativeTabRenderer::onClick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.client.CreativeTabRenderer::onTooltip);
    }
}
