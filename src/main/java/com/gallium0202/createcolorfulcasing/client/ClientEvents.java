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
        CasingCT.registerAll();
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
