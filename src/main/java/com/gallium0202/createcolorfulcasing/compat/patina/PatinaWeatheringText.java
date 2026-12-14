package com.gallium0202.createcolorfulcasing.compat.patina;

import java.util.Locale;
import java.util.Optional;

import com.gallium0202.createcolorfulcasing.registry.WeatheringCompat;
import com.gallium0202.createcolorfulcasing.registry.WeatheringCompat.Action;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

/** 使用 Patina 原生 getType（包含涂蜡信息），不解析来源注册名或假定非铜部件未氧化。 */
public final class PatinaWeatheringText {
    private PatinaWeatheringText() {
    }

    public static Optional<Component> state(Block source) {
        if (source == null) {
            return Optional.empty();
        }
        try {
            Class<?> patina = Class.forName("io.github.mechtasnezhevna.createpatina.block.PatinaBlock");
            if (!patina.isInstance(source)) {
                return Optional.empty();
            }
            // Patina 会给管道父类注入固定 UNAFFECTED 的 getType，附属子类也会继承。
            // 必须有真实来源转换关系，不能仅凭继承接口就认定其可氧化。
            // 同时检查正反向及涂蜡关系，保留最终氧化阶段和已涂蜡部件。
            if (java.util.Arrays.stream(Action.values())
                    .noneMatch(action -> WeatheringCompat.transform(source, action).isPresent())) {
                return Optional.empty();
            }
            Object type = patina.getMethod("getType").invoke(source);
            if (type instanceof Enum<?> weatheringType) {
                return Optional.of(Component.translatable("gui.createpatina.weathering_type."
                        + weatheringType.name().toLowerCase(Locale.ROOT)));
            }
        } catch (ReflectiveOperationException e) {
            // 可选附属缺失或 API 不兼容时，不显示猜测状态。
        }
        return Optional.empty();
    }
}
