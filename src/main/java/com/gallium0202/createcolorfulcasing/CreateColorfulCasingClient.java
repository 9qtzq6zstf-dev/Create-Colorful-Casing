package com.gallium0202.createcolorfulcasing;

import com.gallium0202.createcolorfulcasing.client.ClientEvents;
import com.gallium0202.createcolorfulcasing.client.DynamicCasingPack;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = CreateColorfulCasing.MODID, dist = Dist.CLIENT)
public class CreateColorfulCasingClient {
    public CreateColorfulCasingClient(IEventBus modEventBus) {
        modEventBus.addListener(ClientEvents::onClientSetup);
        modEventBus.addListener(ClientEvents::onBakingCompleted);
        modEventBus.addListener(DynamicCasingPack::register);
        modEventBus.addListener(ClientEvents::registerSpriteSources);
        modEventBus.addListener(ClientEvents::onAtlasStitched);
    }
}
