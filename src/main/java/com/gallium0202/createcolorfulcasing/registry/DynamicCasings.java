package com.gallium0202.createcolorfulcasing.registry;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.RegisterEvent;

/** 玻璃机壳注册入口和来源目录；扫描、来源资源及旧 ID 规则委托给独立模块。 */
public final class DynamicCasings {
    /** 玻璃机壳 -> 源机壳 id */
    public static final Map<Block, ResourceLocation> SOURCE_IDS = new IdentityHashMap<>();
    private static final Map<ResourceLocation, Block> GLASS_BY_SOURCE_ID = new java.util.HashMap<>();
    /** 动态生成的物品（供创造栏使用） */
    public static final List<DeferredItem<? extends Item>> ITEMS = new ArrayList<>();

    private DynamicCasings() {
    }

    /** 源机壳方块；不存在时返回 null（注册表 get 对缺失 id 会返回 AIR）。 */
    public static Block source(Block glassBlock) {
        ResourceLocation id = SOURCE_IDS.get(glassBlock);
        if (id == null) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
    }

    public static ResourceLocation sourceId(Block glassBlock) {
        return SOURCE_IDS.get(glassBlock);
    }

    /** 按注册时记录的来源 ID 查询，不受方块注册顺序或隐藏配置影响。 */
    public static Block glassForSource(Block source) {
        return GLASS_BY_SOURCE_ID.get(BuiltInRegistries.BLOCK.getKey(source));
    }

    /** 源方块存在且未被显式隐藏。 */
    public static boolean isActive(Block glassBlock) {
        Block source = source(glassBlock);
        return source != null && !HiddenCasings.isHidden(SOURCE_IDS.get(glassBlock));
    }

    /** 当前可用的机壳：已注册且不透明。 */
    public static Map<Block, Block> activeSources() {
        Map<Block, Block> map = new java.util.LinkedHashMap<>();
        for (Map.Entry<Block, ResourceLocation> e : SOURCE_IDS.entrySet()) {
            Block source = source(e.getKey());
            if (source != null && !HiddenCasings.isHidden(e.getValue())) {
                map.put(e.getKey(), source);
            }
        }
        return map;
    }

    public static void onRegisterBlocks(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.BLOCK)) {
            return;
        }
        List<ResourceLocation> sourceIds = CasingDiscovery.scanCasingIds();
        sourceIds.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        for (ResourceLocation sourceId : sourceIds) {
            String name = CasingNames.glassPath(sourceId.getNamespace(), sourceId.getPath());
            String legacy = CasingNames.legacyPath(sourceId.getPath());
            CasingLegacyAliases.addLegacyName(legacy, name);
            CasingLegacyAliases.addLegacyName(sourceId.getNamespace() + "_" + legacy, name);
            ResourceLocation glassId = ResourceLocation.fromNamespaceAndPath(
                    CreateColorfulCasing.MODID, name);

            Block glass = new GlassCasingBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS), sourceId);
            event.register(Registries.BLOCK, glassId, () -> glass);
            SOURCE_IDS.put(glass, sourceId);
            GLASS_BY_SOURCE_ID.put(sourceId, glass);
            ITEMS.add(CreateColorfulCasing.ITEMS.register(name,
                    () -> new GlassCasingItem((GlassCasingBlock) glass, new Item.Properties())));
        }
        registerLegacyAliases(event);
        HiddenCasings.load();
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            com.gallium0202.createcolorfulcasing.client.CasingCT.registerAll();
        }
        CreateColorfulCasing.LOGGER.info("[DynamicCasings] 共注册 {} 个玻璃机壳", SOURCE_IDS.size());
    }

    /** 保留原入口及调用阶段，别名规则集中在 CasingLegacyAliases。 */
    public static void registerLegacyAliases(RegisterEvent event) {
        CasingLegacyAliases.registerLegacyAliases(event);
    }

    public static void registerLegacyAliasesForBlocks() {
        CasingLegacyAliases.registerLegacyAliasesForBlocks();
    }

    public static boolean textureOpaque(ResourceLocation blockId) {
        return SourceCasingResources.textureOpaque(blockId);
    }

    public static com.google.gson.JsonObject readJson(String namespace, String path) {
        return SourceCasingResources.readJson(namespace, path);
    }

    public static java.nio.file.Path findResource(String namespace, String path) {
        return SourceCasingResources.findResource(namespace, path);
    }
}
