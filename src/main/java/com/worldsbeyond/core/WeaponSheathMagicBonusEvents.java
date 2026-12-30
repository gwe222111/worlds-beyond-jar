package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Applies optional Iron's Spellbooks attribute bonuses from the equipped sheath.
 *
 * The integration is registry-based and deliberately has no compile-time
 * reference to Iron's Spellbooks, Botania, ExtraBotany, Eternal Tales or
 * Dungeons & Combat. The vanilla/Worlds Beyond sheath set still works without
 * any of those optional mods installed.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeaponSheathMagicBonusEvents {
    private static final List<String> MANAGED_ATTRIBUTES = List.of(
        "irons_spellbooks:fire_spell_power",
        "irons_spellbooks:ice_spell_power",
        "irons_spellbooks:lightning_spell_power",
        "irons_spellbooks:holy_spell_power",
        "irons_spellbooks:ender_spell_power",
        "irons_spellbooks:blood_spell_power",
        "irons_spellbooks:evocation_spell_power",
        "irons_spellbooks:nature_spell_power",
        "irons_spellbooks:eldritch_spell_power",
        "irons_spellbooks:spell_power",
        "irons_spellbooks:max_mana",
        "irons_spellbooks:mana_regen",
        "irons_spellbooks:cast_time_reduction"
    );

    private WeaponSheathMagicBonusEvents() {}

    @SubscribeEvent
    public static void refreshEquippedSheathBonus(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }

        // Remove only modifiers owned by this feature, including stale bonuses
        // after the player changes or unequips a sheath.
        for (String id : MANAGED_ATTRIBUTES) {
            Attribute attribute = attribute(id);
            if (attribute == null) continue;
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) instance.removeModifier(modifierId(id));
        }

        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null) return;
        Optional<SlotResult> found = curios.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem sheath && !sheath.isDisposable());
        if (found.isEmpty()) return;

        WeaponSheathItem sheath = (WeaponSheathItem) found.get().stack().getItem();
        WeaponDurabilitySystem.SheathMaterial material = sheath.material();
        if (!material.hasMagicBonus() || !ModList.get().isLoaded("irons_spellbooks")) return;

        String attributeId = material.magicAttributeId();
        if (!MANAGED_ATTRIBUTES.contains(attributeId)) return;
        Attribute target = attribute(attributeId);
        if (target == null) return;
        AttributeInstance instance = player.getAttribute(target);
        if (instance == null) return;

        AttributeModifier.Operation operation = material.additiveMagicBonus()
            ? AttributeModifier.Operation.ADDITION
            : AttributeModifier.Operation.MULTIPLY_BASE;
        instance.addTransientModifier(new AttributeModifier(
            modifierId(attributeId),
            "Worlds Beyond sheath: " + material.id(),
            material.magicBonus(),
            operation
        ));
    }

    private static Attribute attribute(String registryId) {
        ResourceLocation key = ResourceLocation.tryParse(registryId);
        return key == null ? null : ForgeRegistries.ATTRIBUTES.getValue(key);
    }

    private static UUID modifierId(String registryId) {
        return UUID.nameUUIDFromBytes(
            (WorldsBeyond.MOD_ID + ":weapon_sheath:" + registryId)
                .getBytes(StandardCharsets.UTF_8));
    }
}
