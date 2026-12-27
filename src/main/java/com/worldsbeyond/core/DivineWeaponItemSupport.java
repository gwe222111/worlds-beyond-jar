package com.worldsbeyond.core;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** Shared item stats and tooltip for all personal divine weapons. */
public final class DivineWeaponItemSupport {
    private DivineWeaponItemSupport() {}

    public static Multimap<Attribute, AttributeModifier> attributes(
        DivineWeaponCatalog.Definition definition, EquipmentSlot slot
    ) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();

        ImmutableMultimap.Builder<Attribute, AttributeModifier> modifiers = ImmutableMultimap.builder();
        String id = definition.itemId();
        UUID damageId = UUID.nameUUIDFromBytes(
            ("worldsbeyond:" + id + ":attack_damage").getBytes(StandardCharsets.UTF_8));
        UUID speedId = UUID.nameUUIDFromBytes(
            ("worldsbeyond:" + id + ":attack_speed").getBytes(StandardCharsets.UTF_8));

        // Player base values are 1 damage and 4 attack speed.
        modifiers.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
            damageId, "Worlds Beyond divine weapon damage",
            definition.attackDamage() - 1.0D, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.ATTACK_SPEED, new AttributeModifier(
            speedId, "Worlds Beyond divine weapon speed",
            definition.attackSpeed() - 4.0D, AttributeModifier.Operation.ADDITION));
        return modifiers.build();
    }

    public static void appendTooltip(
        DivineWeaponCatalog.Definition definition,
        ItemStack stack,
        List<Component> tooltip
    ) {
        DivineCatalog.Deity deity = definition.deity();
        String deityName = deity == null ? definition.deityId() : deity.name();

        tooltip.add(Component.literal("Личное оружие бога-покровителя")
            .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Покровитель: " + deityName)
            .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("Урон: " + definition.attackDamage()
            + "  Скорость: " + definition.attackSpeed())
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Стили, стойки и боевые техники изучаются через книги навыков.")
            .withStyle(ChatFormatting.DARK_GRAY));
    }
}
