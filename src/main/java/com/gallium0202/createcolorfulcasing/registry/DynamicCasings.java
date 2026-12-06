package com.gallium0202.createcolorfulcasing.registry;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * 在 BLOCK 注册阶段扫描注册表里的 "*_casing"，动态注册对应的玻璃版本。
 * 命名规则：andesite_casing -> andesite_glass_casing。
 */
public final class DynamicCasings {
    /** 玻璃机壳 -> 源机壳 */
    public static final Map<Block, Block> SOURCE_CASINGS = new IdentityHashMap<>();
    /** 动态生成的物品（供创造栏使用） */
    public static final List<DeferredItem<? extends Item>> ITEMS = new ArrayList<>();

    private static final Set<String> USED_NAMES = new LinkedHashSet<>();

    private DynamicCasings() {
    }

    public static void onRegisterBlocks(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.BLOCK)) {
            return;
        }
        // 先做快照，避免注册过程中遍历正在修改的注册表
        List<Block> snapshot = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            snapshot.add(block);
        }

        for (Block source : snapshot) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(source);
            if (id == null || CreateColorfulCasing.MODID.equals(id.getNamespace())) {
                continue;
            }
            String path = id.getPath();
            if (!path.endsWith("_casing") || isExcluded(source, path)) {
                continue;
            }
            // 只给不透明机壳生成玻璃版：透明/玻璃类机壳（如流光溢彩的照明机壳）不处理
            if (!source.defaultBlockState().canOcclude()) {
                CreateColorfulCasing.LOGGER.debug("[DynamicCasings] 跳过透明机壳: {}", id);
                continue;
            }

            String name = path.substring(0, path.length() - "_casing".length()) + "_glass_casing";
            if (!USED_NAMES.add(name)) {
                name = id.getNamespace() + "_" + name;
                USED_NAMES.add(name);
            }
            ResourceLocation glassId = ResourceLocation.fromNamespaceAndPath(
                    CreateColorfulCasing.MODID, name);

            Block glass = new GlassCasingBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS), source);
            event.register(Registries.BLOCK, glassId, () -> glass);
            SOURCE_CASINGS.put(glass, source);
            ITEMS.add(CreateColorfulCasing.ITEMS.register(name,
                    () -> new GlassCasingItem((GlassCasingBlock) glass, new Item.Properties())));

            CreateColorfulCasing.LOGGER.info("[DynamicCasings] {} -> {}", id, glassId);
        }
        CreateColorfulCasing.LOGGER.info("[DynamicCasings] 共生成 {} 个玻璃机壳", SOURCE_CASINGS.size());
    }

    private static boolean isExcluded(Block block, String path) {
        String className = block.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        return className.contains("glass") || className.contains("crystal")
                || className.contains("prismatic")
                || path.contains("glass") || path.contains("crystal")
                || path.contains("prismatic");
    }
}
