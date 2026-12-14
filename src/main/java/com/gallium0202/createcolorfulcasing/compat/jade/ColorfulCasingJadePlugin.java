package com.gallium0202.createcolorfulcasing.compat.jade;

import com.gallium0202.createcolorfulcasing.registry.GlassPipes;
import net.neoforged.fml.ModList;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade 自行发现此可选插件；公共初始化路径不引用 Jade 类。 */
@WailaPlugin("create_colorful_casing")
public final class ColorfulCasingJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        if (!ModList.get().isLoaded("createpatina")) {
            return;
        }
        registration.registerBlockComponent(PipeWeatheringProvider.INSTANCE, GlassPipes.GlassEncasedPipeBlock.class);
        registration.registerBlockComponent(PipeWeatheringProvider.INSTANCE, GlassPipes.GlassEncasedWindowPipeBlock.class);
    }
}
