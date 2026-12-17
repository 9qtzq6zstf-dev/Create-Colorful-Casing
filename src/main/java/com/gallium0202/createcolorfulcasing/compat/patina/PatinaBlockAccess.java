package com.gallium0202.createcolorfulcasing.compat.patina;

import java.lang.reflect.Method;

import net.minecraft.world.level.block.Block;

/** 延迟解析可选接口一次；不缓存数据映射或具体方块的氧化资格。 */
public final class PatinaBlockAccess {
    private PatinaBlockAccess() {
    }

    private static final class Api {
        static final Method GET_TYPE = resolve();

        private static Method resolve() {
            try {
                return Class.forName("io.github.mechtasnezhevna.createpatina.block.PatinaBlock")
                        .getMethod("getType");
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
    }

    public static boolean supports(Block block) {
        Method method = Api.GET_TYPE;
        return method != null && method.getDeclaringClass().isInstance(block);
    }

    public static Object type(Block block) throws ReflectiveOperationException {
        return supports(block) ? Api.GET_TYPE.invoke(block) : null;
    }
}
