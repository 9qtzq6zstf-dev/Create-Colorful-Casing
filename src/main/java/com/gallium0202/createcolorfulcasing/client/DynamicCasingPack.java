package com.gallium0202.createcolorfulcasing.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;
import com.gallium0202.createcolorfulcasing.registry.DynamicCasings;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * 客户端内存资源包：为动态注册的玻璃机壳生成 blockstate / model / 语言 JSON，
 * 不写入 mod 的资源文件夹。
 */
@OnlyIn(Dist.CLIENT)
public final class DynamicCasingPack {
    private static final String PACK_ID = "create_colorful_casing:dynamic";

    private DynamicCasingPack() {
    }

    public static void register(AddPackFindersEvent event) {
        PackType type = event.getPackType();
        if (type != PackType.CLIENT_RESOURCES) {
            return;
        }
        Map<ResourceLocation, byte[]> resources = buildAssets();
        if (resources.isEmpty()) {
            return;
        }

        int format = SharedConstants.getCurrentVersion().getPackVersion(type);
        byte[] meta = ("{\"pack\":{\"pack_format\":" + format
                + ",\"description\":\"Create: Colorful Casing generated resources\"}}")
                .getBytes(StandardCharsets.UTF_8);

        PackLocationInfo location = new PackLocationInfo(PACK_ID + "_" + (type == PackType.CLIENT_RESOURCES ? "assets" : "data"),
                Component.literal("Create: Colorful Casing (generated)"),
                PackSource.BUILT_IN, Optional.empty());
        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo info) {
                return new DynamicPack(info, resources, meta, format);
            }

            @Override
            public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                return new DynamicPack(info, resources, meta, format);
            }
        };

        Pack pack = Pack.readMetaAndCreate(location, supplier, type,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack == null) {
            CreateColorfulCasing.LOGGER.error("[DynamicCasingPack] 创建资源包失败 ({})", type);
            return;
        }
        event.addRepositorySource(consumer -> consumer.accept(pack));
        CreateColorfulCasing.LOGGER.info("[DynamicCasingPack] 已注入 {} 个资源 ({})",
                resources.size(), type);
    }

    private static Map<ResourceLocation, byte[]> buildAssets() {
        Map<ResourceLocation, byte[]> map = new LinkedHashMap<>();
        CasingSourceCache sources = new CasingSourceCache();

        for (Block glass : DynamicCasings.SOURCE_IDS.keySet()) {
            String name = BuiltInRegistries.BLOCK.getKey(glass).getPath();
            if (!DynamicCasings.isActive(glass)) {
                put(map, "blockstates/" + name + ".json",
                        "{\n  \"variants\": {\"\": {\"model\": \"minecraft:block/air\"}}\n}\n");
                put(map, "models/item/" + name + ".json",
                        "{\n  \"parent\": \"minecraft:block/air\"\n}\n");
                CreateColorfulCasing.LOGGER.warn("[DynamicCasings] 跳过机壳 {}（源方块不存在或已隐藏）",
                        DynamicCasings.sourceId(glass));
                continue;
            }
            Block source = DynamicCasings.source(glass);
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                    DynamicCasings.style(glass);

            if (style.glow()) {
                StringBuilder bs = new StringBuilder("{\n  \"variants\": {\n");
                for (int color = 0; color <= 16; color++) {
                    if (color > 0) {
                        bs.append(",\n");
                    }
                    bs.append("    \"color=").append(color).append("\": {\"model\": \"")
                            .append(CreateColorfulCasing.MODID).append(":block/").append(name).append("\"}");
                }
                bs.append("\n  }\n}\n");
                put(map, "blockstates/" + name + ".json", bs.toString());
            } else {
                put(map, "blockstates/" + name + ".json",
                        "{\n  \"variants\": {\"\": {\"model\": \""
                                + CreateColorfulCasing.MODID + ":block/" + name + "\"}}\n}\n");
            }
            CasingFaces faces = sources.faces(source);
            StringBuilder tex = new StringBuilder();
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                if (tex.length() > 0) {
                    tex.append(",\n");
                }
                String label = faces.group(dir);
                tex.append("    \"").append(dir.getName()).append("\": \"")
                        .append(CasingSprites.plain(source, label, style)).append("\"");
            }
            tex.append(",\n    \"particle\": \"")
                    .append(CasingSprites.plain(source, faces.particleLabel, style)).append("\"");
            put(map, "models/block/" + name + ".json",
                    "{\n  \"parent\": \"minecraft:block/cube\",\n"
                            + (style.glow() ? "  \"ambientocclusion\": false,\n" : "")
                            + "  \"render_type\": \"" + style.renderType() + "\",\n"
                            + "  \"textures\": {\n" + tex + "\n  }\n}\n");

            put(map, "models/item/" + name + ".json",
                    "{\n  \"parent\": \"" + CreateColorfulCasing.MODID + ":block/" + name + "\"\n}\n");

        }
        buildPipes(map, sources);
        buildEncased(map, sources);
        putLang(map, "en_us");
        putLang(map, "zh_cn");
        return map;
    }


    /** 玻璃包壳管道：外壳用玻璃 CT 面板，内层裸管由客户端模型包装器动态叠加。 */
    private static void buildPipes(Map<ResourceLocation, byte[]> map, CasingSourceCache sources) {
        // 相同机壳的外壳模型与内部管道来源无关。只共享不可变输出字节，保留所有旧路径。
        record Shell(byte[] flat, byte[] open) {}
        Map<Block, Shell> shells = new java.util.IdentityHashMap<>();
        for (var variant : com.gallium0202.createcolorfulcasing.registry.EncasingVariants.all()) {
            if (!variant.pipe()) {
                continue;
            }
            Shell shell = shells.computeIfAbsent(variant.glass(), glass -> {
                Block source = DynamicCasings.source(glass);
                var style = DynamicCasings.style(glass);
                String flat = CasingSprites.plain(source, sources.faces(source).group(
                        net.minecraft.core.Direction.UP), style).toString();
                String renderType = style.translucent() ? "minecraft:translucent" : "minecraft:cutout";
                String flatJson = "{\"parent\":\"create:block/encased_fluid_pipe/block_flat\","
                        + (style.glow() ? "\"ambientocclusion\":false," : "")
                        + "\"render_type\":\"" + renderType + "\",\"textures\":{\"0\":\"" + flat
                        + "\",\"particle\":\"" + flat + "\"}}";
                return new Shell(flatJson.getBytes(StandardCharsets.UTF_8),
                        pipeOpeningFrame(flat, renderType).getBytes(StandardCharsets.UTF_8));
            });
            String name = variant.path();
            map.put(ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                    "models/block/" + name + "_flat.json"), shell.flat());
            map.put(ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID,
                    "models/block/" + name + "_open.json"), shell.open());
            boolean window = variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.GLASS_PIPE;
            put(map, "blockstates/" + name + ".json", window
                    ? windowBlockstate(CreateColorfulCasing.MODID, name) : pipeBlockstate(CreateColorfulCasing.MODID, name));
            String parent = window ? "create:block/fluid_pipe/window" : CreateColorfulCasing.MODID + ":block/" + name + "_flat";
            put(map, "models/item/" + name + ".json", "{\"parent\":\"" + parent + "\"}");
        }
    }

    /** 开口面板保留外圈，中间挖 8x8 孔，避免挡住完整管道端头。 */
    /** 开口面板向外偏 0.01，避免和管道端环共面闪烁。 */
    private static String openPanelModel(String texture) {
        return "{\n  \"render_type\": \"minecraft:cutout\",\n"
                + "  \"textures\": {\"0\": \"" + texture + "\", \"particle\": \"" + texture + "\"},\n"
                + "  \"elements\": [{\n"
                + "    \"from\": [0, 0, 15], \"to\": [16, 16, 16.01],\n"
                + "    \"faces\": {\"south\": {\"uv\": [0, 0, 16, 16], \"texture\": \"#0\"}}\n"
                + "  }]\n}\n";
    }

    private static String pipeBlockstate(String ns, String name) {
        String[][] panels = {
                {"down", "x", "-90"}, {"up", "x", "90"}, {"north", "y", "180"},
                {"south", "y", "0"}, {"west", "y", "90"}, {"east", "y", "270"}};
        StringBuilder sb = new StringBuilder("{\n  \"multipart\": [\n");
        boolean first = true;
        for (String[] panel : panels) {
            // 开口边框在 VisiblePipeModel 中按实际连接情况过滤。
            for (String state : new String[]{"false", "true"}) {
                if (!first) {
                    sb.append(",\n");
                }
                first = false;
                sb.append("    {\"apply\": {\"model\": \"").append(ns).append(":block/")
                        .append(name).append(state.equals("false") ? "_flat" : "_open").append("\"");
                if (!panel[2].equals("0")) {
                    sb.append(", \"").append(panel[1]).append("\": ").append(panel[2]);
                }
                sb.append("}, \"when\": {\"").append(panel[0]).append("\": \"")
                        .append(state).append("\"}}");
            }
        }
        // 内部管道及附件由 VisiblePipeModel 使用原版裸管模型完整渲染。
        sb.append("\n  ]\n}\n");
        return sb.toString();
    }

    private static String windowBlockstate(String ns, String name) {
        StringBuilder sb = new StringBuilder("{\n  \"multipart\": [\n");
        boolean first = true;
        String[] axes = {"x", "y", "z"};
        for (String axis : axes) {
            String[] flats;
            if (axis.equals("y")) {
                flats = new String[]{"north|y|180", "south|y|0", "west|y|90", "east|y|270"};
            } else if (axis.equals("x")) {
                flats = new String[]{"down|x|-90", "up|x|90", "north|y|180", "south|y|0"};
            } else {
                flats = new String[]{"down|x|-90", "up|x|90", "west|y|90", "east|y|270"};
            }
            for (String flat : flats) {
                first = appendWindowEntry(sb, first, ns, name + "_flat", axis, flat);
            }
            String[] ends = switch (axis) {
                case "x" -> new String[]{"west|y|90", "east|y|270"};
                case "y" -> new String[]{"down|x|-90", "up|x|90"};
                default -> new String[]{"north|y|180", "south|y|0"};
            };
            for (String end : ends) {
                first = appendWindowEntry(sb, first, ns, name + "_open", axis, end);
            }
        }
        sb.append("\n  ]\n}\n");
        return sb.toString();
    }

    /** 仅挖去原版端环占用的 [3,13] 区域，其余像素与完整玻璃机壳相同。 */
    private static String pipeOpeningFrame(String texture, String renderType) {
        com.google.gson.JsonObject model = new com.google.gson.JsonObject();
        model.addProperty("ambientocclusion", false);
        model.addProperty("render_type", renderType);
        com.google.gson.JsonObject textures = new com.google.gson.JsonObject();
        textures.addProperty("frame", texture);
        textures.addProperty("particle", texture);
        model.add("textures", textures);
        com.google.gson.JsonArray elements = new com.google.gson.JsonArray();
        for (int[] rect : new int[][]{{0, 0, 3, 16}, {13, 0, 16, 16},
                {3, 0, 13, 3}, {3, 13, 13, 16}}) {
            String element = "{\"from\":[" + rect[0] + "," + rect[1] + ",16],\"to\":["
                    + rect[2] + "," + rect[3] + ",16],\"faces\":{\"south\":{\"texture\":\"#frame\","
                    + "\"uv\":[" + rect[0] + "," + (16 - rect[3]) + "," + rect[2] + ","
                    + (16 - rect[1]) + "]}}}";
            elements.add(com.google.gson.JsonParser.parseString(element));
        }
        model.add("elements", elements);
        return model.toString();
    }

    private static boolean appendWindowEntry(StringBuilder sb, boolean first, String ns,
                                             String model, String axis, String spec) {
        if (!first) {
            sb.append(",\n");
        }
        first = false;
        String[] parts = spec.split("\\|");
        sb.append("    {\"apply\": {\"model\": \"").append(ns).append(":block/")
                .append(model).append("\"");
        if (!parts[2].equals("0")) {
            sb.append(", \"").append(parts[1]).append("\": ").append(parts[2]);
        }
        sb.append("}, \"when\": {\"axis\": \"").append(axis).append("\"}}");
        return false;
    }

    /** 从对应机壳的包壳管道模型里读取开口贴图；找不到时回退到 Create 默认。 */
    private static ResourceLocation pipeOpeningTexture(Block source) {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof com.simibubi.create.content.fluids.pipes.EncasedPipeBlock encased)) {
                continue;
            }
            if (encased.getCasing() != source) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            com.google.gson.JsonObject state = DynamicCasings.readJson(id.getNamespace(),
                    "blockstates/" + id.getPath() + ".json");
            String model = findOpenModel(state);
            if (model == null) {
                continue;
            }
            String ns = model.contains(":") ? model.substring(0, model.indexOf(':')) : "minecraft";
            String path = model.contains(":") ? model.substring(model.indexOf(':') + 1) : model;
            com.google.gson.JsonObject json = DynamicCasings.readJson(ns,
                    "models/" + path + ".json");
            if (json == null || !json.has("textures")) {
                continue;
            }
            var textures = json.getAsJsonObject("textures");
            String value = textures.has("0") ? textures.get("0").getAsString()
                    : textures.has("particle") ? textures.get("particle").getAsString() : null;
            if (value != null && !value.startsWith("#")) {
                return ResourceLocation.parse(value);
            }
        }
        return ResourceLocation.parse("create:block/encased_pipe");
    }

    private static String findOpenModel(com.google.gson.JsonObject state) {
        if (state == null || !state.has("multipart")) {
            return null;
        }
        for (var part : state.getAsJsonArray("multipart")) {
            if (!part.isJsonObject() || !part.getAsJsonObject().has("apply")) {
                continue;
            }
            var apply = part.getAsJsonObject().get("apply");
            if (apply.isJsonObject() && apply.getAsJsonObject().has("model")) {
                String model = apply.getAsJsonObject().get("model").getAsString();
                if (model.toLowerCase().contains("open")) {
                    return model;
                }
            }
        }
        return null;
    }

    /** 为 Create 套壳变体生成资源。 */
    private static void buildEncased(Map<ResourceLocation, byte[]> map, CasingSourceCache sources) {
        for (com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Variant variant
                : com.gallium0202.createcolorfulcasing.registry.EncasedVariants.all()) {
            String name = variant.path();
            if (!DynamicCasings.isActive(variant.glass())) {
                put(map, "blockstates/" + name + ".json",
                        "{\n  \"variants\": {\"\": {\"model\": \"minecraft:block/air\"}}\n}\n");
                continue;
            }
            Block source = DynamicCasings.source(variant.glass());
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                    DynamicCasings.style(variant.glass());
            String casing = CasingSprites.plain(source, sources.faces(source).group(
                    net.minecraft.core.Direction.UP), style).toString();
            String opening = sources.opening(source).toString();
            String side = variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Kind.SHAFT
                    ? null : (variant.kind()
                    == com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Kind.LARGE_COGWHEEL
                            ? sources.connectedSide(source)
                            : sources.side(source)).toString();
            String ns = CreateColorfulCasing.MODID;
            switch (variant.kind()) {
                case SHAFT -> {
                    StringBuilder shaftBs = new StringBuilder("{\n  \"variants\": {\n");
                    boolean firstShaft = true;
                    for (int color = 0; color < (style.glow() ? 17 : 1); color++) {
                        String colorPrefix = style.glow() ? "color=" + color + "," : "";
                        String[] axes = {"x", "y", "z"};
                        for (String axis : axes) {
                            if (!firstShaft) {
                                shaftBs.append(",\n");
                            }
                            firstShaft = false;
                            shaftBs.append("    \"").append(colorPrefix).append("axis=").append(axis)
                                    .append("\": {\"model\": \"").append(ns).append(":block/").append(name).append("\"");
                            if (axis.equals("x")) {
                                shaftBs.append(", \"x\": 90, \"y\": 90, \"uvlock\": true");
                            } else if (axis.equals("z")) {
                                shaftBs.append(", \"x\": 90, \"y\": 180, \"uvlock\": true");
                            } else {
                                shaftBs.append(", \"uvlock\": true");
                            }
                            shaftBs.append("}");
                        }
                    }
                    shaftBs.append("\n  }\n}\n");
                    put(map, "blockstates/" + name + ".json", shaftBs.toString());
                    put(map, "models/block/" + name + ".json",
                            EncasedModels.build("create_colorful_casing:block/encased_shaft/block",
                                    casing, opening, null, style.renderType(), style.glow()));
                }
                case COGWHEEL, LARGE_COGWHEEL -> {
                    String base = variant.kind()
                            == com.gallium0202.createcolorfulcasing.registry.EncasedVariants.Kind.COGWHEEL
                                    ? "encased_cogwheel/" : "encased_large_cogwheel/";
                    String[] parts = {"block", "block_top", "block_bottom", "block_top_bottom"};
                    String[] suffixes = {"", "_top", "_bottom", "_top_bottom"};
                    for (int i = 0; i < parts.length; i++) {
                        put(map, "models/block/" + name + suffixes[i] + ".json",
                                EncasedModels.build("create_colorful_casing:block/" + base + parts[i], casing,
                                        opening, side, style.renderType(), style.glow()));
                    }
                    StringBuilder bs = new StringBuilder("{\n  \"variants\": {\n");
                    String[] axes = {"x", "y", "z"};
                    boolean first = true;
                    for (int color = 0; color < (style.glow() ? 17 : 1); color++) {
                        String colorPrefix = style.glow() ? "color=" + color + "," : "";
                        for (String axis : axes) {
                            for (int top = 0; top < 2; top++) {
                                for (int bottom = 0; bottom < 2; bottom++) {
                                    if (!first) {
                                        bs.append(",\n");
                                    }
                                    first = false;
                                    String suffix = top == 0
                                            ? (bottom == 0 ? "" : "_bottom")
                                            : (bottom == 0 ? "_top" : "_top_bottom");
                                    bs.append("    \"").append(colorPrefix).append("axis=").append(axis)
                                            .append(",bottom_shaft=").append(bottom != 0)
                                            .append(",top_shaft=").append(top != 0)
                                            .append("\": {\"model\": \"").append(ns).append(":block/")
                                            .append(name).append(suffix).append("\"");
                                    if (axis.equals("x")) {
                                        bs.append(", \"x\": 90, \"y\": 90");
                                    } else if (axis.equals("z")) {
                                        bs.append(", \"x\": 90, \"y\": 180");
                                    }
                                    bs.append("}");
                                }
                            }
                        }
                    }
                    bs.append("\n  }\n}\n");
                    put(map, "blockstates/" + name + ".json", bs.toString());
                }
            }
        }
    }

    /** 合并静态语言文件，并为每个来源模组补 tab_label 翻译键。 */
    private static void putLang(Map<ResourceLocation, byte[]> map, String lang) {
        // 缓存仅属于本次语言生成，包括不存在的文件；重载时重新读取。
        Map<String, Optional<com.google.gson.JsonObject>> translations = new java.util.HashMap<>();
        com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
        try (var in = DynamicCasingPack.class.getResourceAsStream(
                "/assets/create_colorful_casing/lang/" + lang + ".json")) {
            if (in != null) {
                obj = com.google.gson.JsonParser.parseString(
                        new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } catch (Exception ignored) {
            // 静态语言缺失时用空对象
        }
        for (var variant : com.gallium0202.createcolorfulcasing.registry.EncasingVariants.all()) {
            ResourceLocation sourceId = DynamicCasings.sourceId(variant.glass());
            Block source = DynamicCasings.source(variant.glass());
            String sourceName = sourceId == null ? variant.path() : sourceId.toString();
            if (sourceId != null && source != null) {
                var sourceLang = sourceLanguage(translations, sourceId.getNamespace(), lang);
                if (sourceLang != null && sourceLang.has(source.getDescriptionId())) {
                    sourceName = sourceLang.get(source.getDescriptionId()).getAsString();
                }
            }
            boolean chinese = "zh_cn".equals(lang);
            com.gallium0202.createcolorfulcasing.registry.CasingStyle style =
                    DynamicCasings.style(variant.glass());
            String glassName = chinese
                    ? (sourceName.contains("机壳") ? sourceName.replace("机壳", "玻璃机壳") : "玻璃" + sourceName)
                    : (sourceName.contains("Casing") ? sourceName.replace("Casing", "Glass Casing") : "Glass " + sourceName);
            if (style.clear()) {
                if (chinese) {
                    glassName = glassName.contains("玻璃机壳")
                            ? glassName.replace("玻璃机壳", "通透玻璃机壳")
                            : glassName.replace("玻璃", "通透玻璃");
                } else {
                    glassName = glassName.contains("Glass Casing")
                            ? glassName.replace("Glass Casing", "Clear Glass Casing")
                            : glassName.replace("Glass", "Clear Glass");
                }
            } else if (style.glow()) {
                if (chinese) {
                    glassName = glassName.contains("玻璃机壳")
                            ? glassName.replace("玻璃机壳", "辉光机壳")
                            : glassName.replace("玻璃", "辉光");
                } else {
                    glassName = glassName.contains("Glass Casing")
                            ? glassName.replace("Glass Casing", "Nixie Casing")
                            : glassName.replace("Glass", "Nixie");
                }
            } else if (style.stained()) {
                if (chinese) {
                    glassName = glassName.contains("玻璃机壳")
                            ? glassName.replace("玻璃机壳", style.displayNameZh() + "玻璃机壳")
                            : glassName.replace("玻璃", style.displayNameZh() + "玻璃");
                } else {
                    glassName = glassName.contains("Glass Casing")
                            ? glassName.replace("Glass Casing", style.displayNameEn() + " Glass Casing")
                            : glassName.replace("Glass", style.displayNameEn() + " Glass");
                }
            }
            boolean window = variant.kind()
                    == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.GLASS_PIPE;
            String partName = localizedBlockName(translations, variant.source(), lang,
                    chinese ? (window ? "玻璃流体管道" : variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.SHAFT
                            ? "传动杆" : variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.LARGE_COGWHEEL
                            ? "大齿轮" : "齿轮")
                            : (window ? "Glass Fluid Pipe" : variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.SHAFT
                            ? "Shaft" : variant.kind() == com.gallium0202.createcolorfulcasing.registry.EncasingVariants.Kind.LARGE_COGWHEEL
                            ? "Large Cogwheel" : "Cogwheel"));
            obj.addProperty(variant.block().getDescriptionId(), chinese
                    ? glassName + "包裹的" + partName
                    : glassName + " Encased " + partName);
        }
        for (Block glass : DynamicCasings.SOURCE_IDS.keySet()) {
            ResourceLocation sourceId = DynamicCasings.sourceId(glass);
            if (sourceId == null) {
                continue;
            }
            String namespace = sourceId.getNamespace();
            obj.addProperty("item.create_colorful_casing.tab_label." + namespace,
                    displayName(namespace));
        }
        put(map, "lang/" + lang + ".json", obj.toString());
    }

    private static String displayName(String namespace) {
        return net.neoforged.fml.ModList.get().getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(namespace);
    }

    private static com.google.gson.JsonObject sourceLanguage(
            Map<String, Optional<com.google.gson.JsonObject>> cache, String namespace, String lang) {
        return cache.computeIfAbsent(namespace, ns -> Optional.ofNullable(
                DynamicCasings.readJson(ns, "lang/" + lang + ".json"))).orElse(null);
    }

    private static String localizedBlockName(Map<String, Optional<com.google.gson.JsonObject>> cache,
                                              Block block, String lang, String fallback) {
        var id = BuiltInRegistries.BLOCK.getKey(block);
        var translations = sourceLanguage(cache, id.getNamespace(), lang);
        if (translations != null && translations.has(block.getDescriptionId())) {
            return translations.get(block.getDescriptionId()).getAsString();
        }
        return fallback;
    }

    private static void put(Map<ResourceLocation, byte[]> map, String path, String json) {
        map.put(ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, path),
                json.getBytes(StandardCharsets.UTF_8));
    }

    private static final class DynamicPack implements PackResources {
        private final PackLocationInfo location;
        private final Map<ResourceLocation, byte[]> resources;
        private final byte[] meta;
        private final int format;

        private DynamicPack(PackLocationInfo location, Map<ResourceLocation, byte[]> resources,
                            byte[] meta, int format) {
            this.location = location;
            this.resources = resources;
            this.meta = meta;
            this.format = format;
        }

        @Override
        public IoSupplier<InputStream> getRootResource(String... elements) {
            if (elements.length == 1 && "pack.mcmeta".equals(elements[0])) {
                return () -> new ByteArrayInputStream(meta);
            }
            return null;
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
            byte[] bytes = resources.get(location);
            return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
        }

        @Override
        public void listResources(PackType type, String namespace, String path,
                                  ResourceOutput output) {
            String prefix = path.isEmpty() ? "" : path + "/";
            resources.forEach((location, bytes) -> {
                if (location.getNamespace().equals(namespace)
                        && location.getPath().startsWith(prefix)) {
                    output.accept(location, () -> new ByteArrayInputStream(bytes));
                }
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return Set.of(CreateColorfulCasing.MODID);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) throws IOException {
            if (deserializer == PackMetadataSection.TYPE) {
                return (T) new PackMetadataSection(
                        Component.literal("Create: Colorful Casing generated resources"), format);
            }
            return null;
        }

        @Override
        public PackLocationInfo location() {
            return location;
        }

        @Override
        public void close() {
        }
    }
}
