package com.gallium0202.createcolorfulcasing;

import com.gallium0202.createcolorfulcasing.datagen.ModDataGenerators;
import com.gallium0202.createcolorfulcasing.registry.ModBlocks;
import com.mojang.logging.LogUtils;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import org.slf4j.Logger;

@Mod(CreateColorfulCasing.MODID)
public class CreateColorfulCasing {
    public static final String MODID = "create_colorful_casing";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public CreateColorfulCasing(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        ModBlocks.init();
        modEventBus.addListener(ModDataGenerators::gatherData);
        modEventBus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ModBlocks.ANDESITE_GLASS_CASING_ITEM);
        }
    }
}
