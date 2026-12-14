package com.gallium0202.createcolorfulcasing.compat.patina;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

/** 可选 Patina 配置桥接；不缓存配置值，保留运行时配置变更行为。 */
public final class PatinaConfigCompat {
    private PatinaConfigCompat() {
    }

    public static boolean naturalEnabled() {
        if (!ModList.get().isLoaded("createpatina")) {
            return true;
        }
        try {
            Class<?> configClass = Class.forName("io.github.mechtasnezhevna.createpatina.PatinaConfig");
            Object config = configClass.getField("CONFIG").get(null);
            var value = (ModConfigSpec.ConfigValue<?>) configClass
                    .getField("IS_RANDOM_TICK_WEATHERING_ENABLED").get(config);
            return Boolean.TRUE.equals(value.get());
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
