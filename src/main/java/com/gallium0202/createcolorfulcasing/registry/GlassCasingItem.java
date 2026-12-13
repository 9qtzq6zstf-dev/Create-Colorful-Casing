package com.gallium0202.createcolorfulcasing.registry;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** BlockItem 默认用语言键取名，这里改成跟方块一样的派生名。 */
public class GlassCasingItem extends BlockItem {
    public GlassCasingItem(GlassCasingBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        if (this.getBlock() instanceof GlassCasingBlock glass) {
            Component name = GlassCasingBlock.displayName(glass.sourceId());
            if (glass.style().clear()) {
                String text = name.getString()
                        .replace("玻璃机壳", "通透玻璃机壳")
                        .replace("Glass Casing", "Clear Glass Casing");
                return Component.literal(text);
            }
            return name;
        }
        return super.getName(stack);
    }
}
