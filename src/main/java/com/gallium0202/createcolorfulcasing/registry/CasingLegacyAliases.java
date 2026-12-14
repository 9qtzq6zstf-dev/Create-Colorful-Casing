package com.gallium0202.createcolorfulcasing.registry;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;

/** 旧注册路径别名；保持来源唯一时迁移、有歧义时不猜测的规则。 */
final class CasingLegacyAliases {
    private static final Map<String, Set<String>> LEGACY_NAMES = new LinkedHashMap<>();

    private CasingLegacyAliases() {
    }

    static void addLegacyName(String legacy, String canonical) {
        LEGACY_NAMES.computeIfAbsent(legacy, key -> new LinkedHashSet<>()).add(canonical);
    }

    static void registerLegacyAliases(RegisterEvent event) {
        boolean blocks = event.getRegistryKey().equals(Registries.BLOCK);
        boolean items = event.getRegistryKey().equals(Registries.ITEM);
        if (!blocks && !items) {
            return;
        }
        String[] suffixes = blocks
                ? new String[]{"", "_encased_shaft", "_encased_cogwheel", "_encased_large_cogwheel",
                        "_glass_encased_pipe", "_glass_encased_window_pipe"}
                : new String[]{"", "_glass_encased_pipe", "_glass_encased_window_pipe"};
        LEGACY_NAMES.forEach((legacy, targets) -> {
            if (targets.size() != 1) {
                if (blocks) {
                    CreateColorfulCasing.LOGGER.warn(
                            "[DynamicCasings] 旧 ID {} 来源不唯一，无法自动迁移: {}", legacy, targets);
                }
                return;
            }
            String target = targets.iterator().next();
            for (String suffix : suffixes) {
                ResourceLocation from = ResourceLocation.fromNamespaceAndPath(
                        CreateColorfulCasing.MODID, legacy + suffix);
                ResourceLocation to = ResourceLocation.fromNamespaceAndPath(
                        CreateColorfulCasing.MODID, target + suffix);
                if (blocks) {
                    BuiltInRegistries.BLOCK.addAlias(from, to);
                } else {
                    BuiltInRegistries.ITEM.addAlias(from, to);
                }
            }
        });
    }

    static void registerLegacyAliasesForBlocks() {
        String[] suffixes = {"_encased_shaft", "_encased_cogwheel", "_encased_large_cogwheel",
                "_glass_encased_pipe", "_glass_encased_window_pipe"};
        LEGACY_NAMES.forEach((legacy, targets) -> {
            if (targets.size() == 1) {
                for (String suffix : suffixes) {
                    BuiltInRegistries.BLOCK.addAlias(ResourceLocation.fromNamespaceAndPath(
                            CreateColorfulCasing.MODID, legacy + suffix), ResourceLocation.fromNamespaceAndPath(
                            CreateColorfulCasing.MODID, targets.iterator().next() + suffix));
                }
            }
        });
    }
}
