package com.worldsbeyond.core;

import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Ranged divine bow that retains vanilla projectile behavior and Epic Fight's bow capability. */
public final class DivineBowItem extends BowItem {
    private final DivineWeaponCatalog.Definition definition;

    public DivineBowItem(DivineWeaponCatalog.Definition definition) {
        super(new Properties().stacksTo(1).durability(definition.durability()));
        this.definition = definition;
    }

    public DivineWeaponCatalog.Definition definition() {
        return definition;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return DivineWeaponItemSupport.attributes(definition, slot);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        DivineWeaponItemSupport.appendTooltip(definition, stack, tooltip);
    }
}
