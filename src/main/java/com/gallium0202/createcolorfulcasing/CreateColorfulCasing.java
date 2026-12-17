package com.gallium0202.createcolorfulcasing;

import com.gallium0202.createcolorfulcasing.datagen.ModDataGenerators;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;
import com.gallium0202.createcolorfulcasing.registry.ModCreativeTabs;
import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

import org.slf4j.Logger;

@Mod(CreateColorfulCasing.MODID)
public class CreateColorfulCasing {
    public static final String MODID = "create_colorful_casing";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final net.neoforged.neoforge.registries.DeferredItem<
            com.gallium0202.createcolorfulcasing.registry.TabMarkerItem> TAB_MARKER =
            ITEMS.register("tab_marker",
                    com.gallium0202.createcolorfulcasing.registry.TabMarkerItem::new);

    public CreateColorfulCasing(IEventBus modEventBus) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.WaxingLookup::updated);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.WaxingLookup::stopped);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.WeatheringInteractions::tool);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.WeatheringInteractions::wax);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.diagnostics.EncasingChecks::verify);
        com.gallium0202.createcolorfulcasing.registry.AddonKineticVariants.TYPES.register(modEventBus);
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                event.enqueueWork(com.gallium0202.createcolorfulcasing.registry.AddonKineticVariants::setup));
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);

        modEventBus.addListener(DynamicCasings::onRegisterBlocks);
        modEventBus.addListener(com.gallium0202.createcolorfulcasing.registry.EncasingVariants::register);
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
                event.enqueueWork(com.gallium0202.createcolorfulcasing.registry.AddonPipeVariants::setup));
        modEventBus.addListener(com.gallium0202.createcolorfulcasing.registry.DynamicDataPack::register);
        modEventBus.addListener(
                com.gallium0202.createcolorfulcasing.registry.EncasedVariants::addToCreate);
        modEventBus.addListener(ModDataGenerators::gatherData);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.GlassPipeEncaseHandler::onUseItemOn);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.GlowDyeHandler::onRightClick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.GlowPlacementHandler::onRightClick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.GlowPlacementHandler::onPlace);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.gallium0202.createcolorfulcasing.registry.GlowPlacementHandler::onServerTick);
    }
}
