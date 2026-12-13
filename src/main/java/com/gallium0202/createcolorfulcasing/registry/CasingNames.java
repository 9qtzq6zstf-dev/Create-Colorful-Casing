package com.gallium0202.createcolorfulcasing.registry;

/** 注册路径保留来源命名空间，以斜杠分隔，避免下划线拼接造成冲突。 */
public final class CasingNames {
    private CasingNames() {
    }

    public static String glassPath(String namespace, String sourcePath) {
        return namespace + "/" + legacyPath(sourcePath);
    }

    public static String legacyPath(String sourcePath) {
        String base = sourcePath.endsWith("_casing")
                ? sourcePath.substring(0, sourcePath.length() - "_casing".length()) : sourcePath;
        return base + "_glass_casing";
    }
}
