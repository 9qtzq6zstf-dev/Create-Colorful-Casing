package com.gallium0202.createcolorfulcasing.client;

import java.util.LinkedHashMap;
import java.util.Map;

import com.gallium0202.createcolorfulcasing.CreateColorfulCasing;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** 在创造栏里按来源模组画横跨 9 格的横幅，并阻止占位物品被拿走。 */
@OnlyIn(Dist.CLIENT)
public final class CreativeTabRenderer {
    private static final String LANG_PREFIX = "item.create_colorful_casing.tab_label.";
    private static final ResourceLocation FALLBACK =
            ResourceLocation.fromNamespaceAndPath(CreateColorfulCasing.MODID, "creative_tab/default");
    private static Map<String, ResourceLocation> banners = Map.of();

    private CreativeTabRenderer() {
    }

    /** 资源重载时收集 textures/gui/sprites/creative_tab/<名字>.png。 */
    public static void loadBanners(ResourceManager manager) {
        Map<String, ResourceLocation> found = new LinkedHashMap<>();
        manager.listResources("textures/gui/sprites/creative_tab",
                id -> id.getPath().endsWith(".png")).forEach((id, resource) -> {
                    String path = id.getPath();
                    String file = path.substring(path.lastIndexOf('/') + 1);
                    String name = file.substring(0, file.length() - ".png".length());
                    found.put(name, ResourceLocation.fromNamespaceAndPath(
                            id.getNamespace(), "creative_tab/" + name));
                });
        banners = found;
        CreateColorfulCasing.LOGGER.info("[CreativeTab] 横幅资源: {}", banners);
    }

    public static void onRender(ContainerScreenEvent.Render.Foreground event) {
        if (!(event.getContainerScreen() instanceof CreativeModeInventoryScreen screen)) {
            return;
        }
        Map<String, int[]> rows = new LinkedHashMap<>();
        for (Slot slot : screen.getMenu().slots) {
            if (slot.index >= 45) {
                continue;
            }
            ItemStack stack = slot.getItem();
            if (!CreativeTabLayout.isBanner(stack)) {
                continue;
            }
            String namespace = CreativeTabLayout.group(stack);
            int[] rect = rows.get(namespace);
            if (rect == null) {
                rows.put(namespace, new int[]{slot.x, slot.y, slot.x, slot.y});
            } else {
                rect[0] = Math.min(rect[0], slot.x);
                rect[1] = Math.min(rect[1], slot.y);
                rect[2] = Math.max(rect[2], slot.x);
                rect[3] = Math.max(rect[3], slot.y);
            }
        }
        if (rows.isEmpty()) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        for (Map.Entry<String, int[]> entry : rows.entrySet()) {
            int[] rect = entry.getValue();
            int x = left + rect[0] - 1;
            int y = top + rect[1] - 1;
            int width = rect[2] - rect[0] + 18;
            ResourceLocation sprite = banners.getOrDefault(entry.getKey(), FALLBACK);
            graphics.blitSprite(sprite, x, y, width, 18);
            Component name = CreativeTabTitles.titleFor(entry.getKey());
            graphics.drawString(screen.getMinecraft().font, name, x + 6, y + 5, 0xFFFFFFFF, true);
        }
    }

    /** 占位物品和横幅行的物品一律不显示 tooltip。 */
    public static void onTooltip(net.neoforged.neoforge.client.event.RenderTooltipEvent.Pre event) {
        if (CreativeTabLayout.isMarker(event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen screen)) {
            return;
        }
        Slot slot = screen.getSlotUnderMouse();
        if (slot != null && CreativeTabLayout.isMarker(slot.getItem())) {
            event.setCanceled(true);
        }
    }
}
