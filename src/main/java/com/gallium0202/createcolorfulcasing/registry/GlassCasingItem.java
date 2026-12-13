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
            return glass.style().clear()
                    ? Component.translatable("block.create_colorful_casing.clear_prefix")
                            .append(name)
                    : name;
        }
        return super.getName(stack);
    }
}
