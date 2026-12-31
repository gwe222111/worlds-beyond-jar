package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Item with translated, multi-line in-game lore. */
public final class LoreItem extends Item {
    private final String id;

    public LoreItem(String id) {
        super(new Item.Properties());
        this.id = id;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        for (int line = 1; line <= 3; line++) {
            String key = "item.worldsbeyond." + id + ".tooltip." + line;
            Component text = Component.translatable(key);
            if (!text.getString().equals(key)) {
                tooltip.add(text);
            }
        }
    }
}
