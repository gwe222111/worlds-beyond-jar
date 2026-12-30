package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.event.CurioChangeEvent;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Keeps one functional cloak profile active. Temperature bonuses are optional
 * through Cold Sweat; attack and defence bonuses use vanilla attributes and
 * work even when Cold Sweat is not installed.
 *
 * A cosmetic wardrobe cloak in the native body slot is deliberately ignored.
 * Gliding cloaks remain in the chest slot and keep the normal flight behaviour.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CloakTemperatureCompat {
    private static final ResourceLocation FREEZING_POINT =
        new ResourceLocation("cold_sweat", "freezing_point");
    private static final ResourceLocation BURNING_POINT =
        new ResourceLocation("cold_sweat", "burning_point");

    private static final UUID COLD_MODIFIER_ID =
        UUID.fromString("1e8b1aa2-6af2-47a0-95dc-b9d99dc28a11");
    private static final UUID HEAT_MODIFIER_ID =
        UUID.fromString("b7dff99e-3154-4d1c-9951-46cf04f0f9b2");
    private static final UUID DAMAGE_MODIFIER_ID =
        UUID.fromString("8ca5c53b-214e-4852-8e65-7c56e8830bd1");
    private static final UUID ARMOR_MODIFIER_ID =
        UUID.fromString("e9de72ea-490d-4c48-b2a7-c9d9c26e75ba");
    private static final UUID TOUGHNESS_MODIFIER_ID =
        UUID.fromString("cc5f2041-8d85-49c7-b09f-7c7dce78e9d8");
    private static final UUID MAX_MANA_MODIFIER_ID =
        UUID.fromString("a012f51f-71d8-4828-a8bc-4f4e3e1a1001");
    private static final UUID MANA_REGEN_MODIFIER_ID =
        UUID.fromString("a012f51f-71d8-4828-a8bc-4f4e3e1a1002");
    private static final UUID SPELL_POWER_MODIFIER_ID =
        UUID.fromString("a012f51f-71d8-4828-a8bc-4f4e3e1a1003");

    private static final ResourceLocation IRONS_MAX_MANA =
        new ResourceLocation("irons_spellbooks", "max_mana");
    private static final ResourceLocation IRONS_MANA_REGEN =
        new ResourceLocation("irons_spellbooks", "mana_regen");
    private static final ResourceLocation IRONS_SPELL_POWER =
        new ResourceLocation("irons_spellbooks", "spell_power");

    private static final int FALLBACK_REFRESH_TICKS = 20;

    private CloakTemperatureCompat() {}

    @SubscribeEvent
    public static void updateCloakEffectsOnCurioChange(CurioChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;
        if (!CapesAndCloaksCuriosCompat.isCloak(event.getFrom())
            && !CapesAndCloaksCuriosCompat.isCloak(event.getTo())) return;
        refreshCloakEffects(player);
    }

    @SubscribeEvent
    public static void updateCloakEffectsOnChestEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)
            || player.level().isClientSide()
            || event.getSlot() != EquipmentSlot.CHEST) return;
        if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(event.getFrom())
            && !CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(event.getTo())) return;
        refreshCloakEffects(player);
    }

    /** Reconcile every second as a safety net for login, respawn and third-party inventory edits. */
    @SubscribeEvent
    public static void updateCloakEffects(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide()
            || player.tickCount % FALLBACK_REFRESH_TICKS != 0) return;
        refreshCloakEffects(player);
    }

    @SubscribeEvent
    public static void clearCloakEffectsOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        applyModifier(player, Attributes.ATTACK_DAMAGE, DAMAGE_MODIFIER_ID,
            "worldsbeyond_cloak_damage", 0.0D);
        applyModifier(player, Attributes.ARMOR, ARMOR_MODIFIER_ID,
            "worldsbeyond_cloak_armor", 0.0D);
        applyModifier(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_MODIFIER_ID,
            "worldsbeyond_cloak_toughness", 0.0D);
        applyModifier(player, IRONS_MAX_MANA, MAX_MANA_MODIFIER_ID,
            "worldsbeyond_cloak_max_mana", 0.0D);
        applyModifier(player, IRONS_MANA_REGEN, MANA_REGEN_MODIFIER_ID,
            "worldsbeyond_cloak_mana_regen", 0.0D);
        applyModifier(player, IRONS_SPELL_POWER, SPELL_POWER_MODIFIER_ID,
            "worldsbeyond_cloak_spell_power", 0.0D);

        if (ModList.get().isLoaded("cold_sweat")) {
            applyModifier(player, FREEZING_POINT, COLD_MODIFIER_ID,
                "worldsbeyond_cloak_cold_resistance", 0.0D);
            applyModifier(player, BURNING_POINT, HEAT_MODIFIER_ID,
                "worldsbeyond_cloak_heat_resistance", 0.0D);
        }
    }

    private static void refreshCloakEffects(Player player) {
        EquippedCloakProfile active = findActiveCloak(player);
        CloakCombatProfile.Stats combat = active == null
            ? new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D)
            : active.combat();

        applyModifier(player, Attributes.ATTACK_DAMAGE, DAMAGE_MODIFIER_ID,
            "worldsbeyond_cloak_damage", combat.attackDamage());
        applyModifier(player, Attributes.ARMOR, ARMOR_MODIFIER_ID,
            "worldsbeyond_cloak_armor", combat.armor());
        applyModifier(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_MODIFIER_ID,
            "worldsbeyond_cloak_toughness", combat.armorToughness());

        CloakLiningData.MagicStats magic = active == null
            ? CloakLiningData.MagicStats.ZERO : active.magic();
        applyModifier(player, IRONS_MAX_MANA, MAX_MANA_MODIFIER_ID,
            "worldsbeyond_cloak_max_mana", magic.maxMana());
        applyModifier(player, IRONS_MANA_REGEN, MANA_REGEN_MODIFIER_ID,
            "worldsbeyond_cloak_mana_regen", magic.manaRegen());
        applyModifier(player, IRONS_SPELL_POWER, SPELL_POWER_MODIFIER_ID,
            "worldsbeyond_cloak_spell_power", magic.spellPower());

        if (!ModList.get().isLoaded("cold_sweat")) return;
        CloakThermalProfile.Resistance resistance = active == null
            ? null : active.resistance();
        applyModifier(player, FREEZING_POINT, COLD_MODIFIER_ID,
            "worldsbeyond_cloak_cold_resistance",
            resistance == null ? 0.0D : resistance.freezingPointModifier());
        applyModifier(player, BURNING_POINT, HEAT_MODIFIER_ID,
            "worldsbeyond_cloak_heat_resistance",
            resistance == null ? 0.0D : resistance.burningPointModifier());
    }

    private static EquippedCloakProfile findActiveCloak(Player player) {
        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        List<EquippedCloakProfile> profiles = new ArrayList<>();

        if (curios != null) {
            for (SlotResult result : curios.findCurios(CapesAndCloaksCuriosCompat::isCloak)) {
                String slotId = result.slotContext().identifier();
                // Wardrobe-selected body garments are visual-only and provide no combat or temperature stats.
                if ("body".equals(slotId) && CloakWardrobeService.isAppearanceOnly(result.stack())) continue;
                addProfile(profiles, result.stack(), slotPriority(slotId));
            }
        }

        // Chest-slot cloaks include native gliding transformations and keep priority over cosmetic looks.
        ItemStack chestItem = player.getItemBySlot(EquipmentSlot.CHEST);
        if (CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(chestItem)) {
            addProfile(profiles, chestItem, 3);
        }

        if (profiles.isEmpty()) return null;
        int preferredSlot = profiles.stream()
            .mapToInt(EquippedCloakProfile::slotPriority).max().orElse(0);
        return profiles.stream()
            .filter(profile -> profile.slotPriority() == preferredSlot)
            .max(Comparator.comparingDouble(CloakTemperatureCompat::combinedProfileScore))
            .orElse(null);
    }

    private static void addProfile(List<EquippedCloakProfile> target, ItemStack stack, int priority) {
        if (stack == null || stack.isEmpty() || !CloakDurabilityService.isUsable(stack)) return;
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemId == null) return;

        CloakThermalProfile.Resistance thermal =
            CloakThermalProfile.forRegistryPath(itemId.getPath());
        CloakCombatProfile.Stats combat =
            CloakCombatProfile.forRegistryPath(itemId.getPath());
        if (thermal == null || combat == null) return;

        target.add(new EquippedCloakProfile(priority,
            CloakLiningData.withLining(thermal, stack),
            CloakLiningData.withLining(combat, stack),
            CloakLiningData.withMagic(stack)));
    }

    private static double combinedProfileScore(EquippedCloakProfile profile) {
        CloakCombatProfile.Stats stats = profile.combat();
        CloakThermalProfile.Resistance thermal = profile.resistance();
        return stats.attackDamage() + stats.armor() * 0.25D
            + stats.armorToughness() * 0.75D + thermal.cold() + thermal.heat();
    }

    private static int slotPriority(String slotId) {
        if (CapesAndCloaksCuriosCompat.SLOT_ID.equals(slotId)) return 2;
        if ("body".equals(slotId)) return 1;
        return 0;
    }

    private record EquippedCloakProfile(
        int slotPriority,
        CloakThermalProfile.Resistance resistance,
        CloakCombatProfile.Stats combat,
        CloakLiningData.MagicStats magic) {}

    private static void applyModifier(Player player, ResourceLocation attributeId,
                                      UUID modifierId, String name, double amount) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(attributeId);
        if (attribute != null) applyModifier(player, attribute, modifierId, name, amount);
    }

    private static void applyModifier(Player player, Attribute attribute,
                                      UUID modifierId, String name, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;

        AttributeModifier existing = instance.getModifier(modifierId);
        if (amount <= 0.0D) {
            if (existing != null) instance.removeModifier(modifierId);
            return;
        }

        if (existing != null && existing.getAmount() == amount
            && existing.getOperation() == AttributeModifier.Operation.ADDITION) return;
        if (existing != null) instance.removeModifier(modifierId);
        instance.addTransientModifier(new AttributeModifier(
            modifierId, name, amount, AttributeModifier.Operation.ADDITION));
    }
}
