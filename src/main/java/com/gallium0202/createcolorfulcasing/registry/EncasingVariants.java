package com.gallium0202.createcolorfulcasing.registry;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllBlocks;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.RegisterEvent;

/** 原版与附属变体的唯一注册入口及来源目录。具体方块行为由各类型工厂提供。 */
public final class EncasingVariants {
    public enum Kind { PIPE, GLASS_PIPE, SHAFT, COGWHEEL, LARGE_COGWHEEL }

    public record Variant(Block source, Block glass, Block block, Kind kind) {
        public String path() {
            return BuiltInRegistries.BLOCK.getKey(block).getPath();
        }

        public boolean pipe() {
            return kind == Kind.PIPE || kind == Kind.GLASS_PIPE;
        }
    }

    private static boolean registered;
    private static List<Variant> variants = List.of();
    private static final java.util.Map<Block, Variant> BY_BLOCK = new java.util.IdentityHashMap<>();
    private record Key(Block source, Block glass, Kind kind) {}
    private static final java.util.Map<Key, Variant> BY_COMPONENTS = new java.util.HashMap<>();

    private EncasingVariants() {
    }

    public static List<Variant> all() {
        return variants;
    }

    public static void register(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.ITEM) || registered) {
            return;
        }
        // 显式保证来源确认和玻璃机壳注册先于包壳目录，不依赖监听器注册顺序。
        DynamicCasings.onRegisterBlocks(event);
        registered = true;
        // 所有来源方块此时已注册；使用原有路径工厂以保持存档 ID。
        var glasses = DynamicCasings.SOURCE_IDS.keySet().stream().sorted(java.util.Comparator.comparing(
                block -> BuiltInRegistries.BLOCK.getKey(block).toString())).toList();
        for (Block glass : glasses) {
            String name = BuiltInRegistries.BLOCK.getKey(glass).getPath();
            EncasedVariants.register(event, glass, name);
            GlassPipes.register(event, glass, name);
        }
        AddonPipeVariants.register(event);
        AddonKineticVariants.register(event);
        List<Variant> catalog = new ArrayList<>();
        for (var pipe : GlassPipes.all()) {
            catalog.add(new Variant(AllBlocks.FLUID_PIPE.get(), pipe.glass(), pipe.normal(), Kind.PIPE));
            catalog.add(new Variant(AllBlocks.GLASS_FLUID_PIPE.get(), pipe.glass(), pipe.window(), Kind.GLASS_PIPE));
        }
        for (var pipe : AddonPipeVariants.all()) {
            catalog.add(new Variant(pipe.source(), pipe.glass(), pipe.block(), pipe.window() ? Kind.GLASS_PIPE : Kind.PIPE));
        }
        for (var kinetic : EncasedVariants.all()) {
            var addon = AddonKineticVariants.get(kinetic.block());
            Block source = addon != null ? addon.source() : switch (kinetic.kind()) {
                case SHAFT -> AllBlocks.SHAFT.get();
                case COGWHEEL -> AllBlocks.COGWHEEL.get();
                case LARGE_COGWHEEL -> AllBlocks.LARGE_COGWHEEL.get();
            };
            catalog.add(new Variant(source, kinetic.glass(), kinetic.block(), Kind.valueOf(kinetic.kind().name())));
        }
        variants = List.copyOf(catalog);
        variants.forEach(v -> {
            BY_BLOCK.put(v.block(), v);
            if (BY_COMPONENTS.putIfAbsent(new Key(v.source(), v.glass(), v.kind()), v) != null) {
                throw new IllegalStateException("Duplicate encasing variant: " + v);
            }
        });
    }

    public static Variant get(Block block) {
        return BY_BLOCK.get(block);
    }

    /** 来源、机壳和类型必须精确匹配；不存在时返回 null。 */
    public static Variant find(Block source, Block glass, Kind kind) {
        return BY_COMPONENTS.get(new Key(source, glass, kind));
    }
}
