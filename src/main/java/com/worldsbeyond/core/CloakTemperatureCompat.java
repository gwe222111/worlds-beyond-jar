package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
import java.util.List;
import java.util.UUID;

/**
 * Optional Cold Sweat bridge. Ordinary cloaks, mantles and chest-slot gliding
 * cloaks share one thermal system. A gliding cloak stays in the chest slot so
 * Capes & Cloaks can keep its native elytra flight behaviour.
 *
 * CurioChangeEvent and LivingEquipmentChangeEvent reconcile equipment changes;
 * the periodic player tick is a recovery path for login, clone, or third-party
 * inventory edits. Cold Sweat is accessed only through registered attributes.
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

    private static final int FALLBACK_REFRESH_TICKS = 20;

    private CloakTemperatureCompat() {}

    /** Curios reports changes in the accessory slots. */
    @SubscribeEvent
    public static void updateCloakInsulationOnCurioChange(CurioChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)
            || !isThermalIntegrationAvailable(player)) {
            return;
        }

        if (!CapesAndCloaksCuriosCompat.isCloak(event.getFrom())
            && !CapesAndCloaksCuriosCompat.isCloak(event.getTo())) {
            return;
        }

        refreshCloakInsulation(player);
    }

    /**
     * Forge fires this on the server when chest equipment changes. Check any
     * Capes & Cloaks cloak item, not just a guessed "gliding_*" registry path:
     * a gliding transformation may keep its base cloak ID and store flight
     * state in the stack. This catches both representations and preserves flight.
     */
    @SubscribeEvent
    public static void updateCloakInsulationOnChestEquipmentChange(
        LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)
            || event.getSlot() != EquipmentSlot.CHEST
            || !isThermalIntegrationAvailable(player)) {
            return;
        }

        if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(event.getFrom())
            && !CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(event.getTo())) {
            return;
        }

        refreshCloakInsulation(player);
    }

    /** Reconcile every second as a safety net for unusual inventory mutations. */
    @SubscribeEvent
    public static void updateCloakInsulation(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END
            || !isThermalIntegrationAvailable(player)
            || player.tickCount % FALLBACK_REFRESH_TICKS != 0) {
            return;
        }

        refreshCloakInsulation(player);
    }

    @SubscribeEvent
    public static void clearCloakInsulationOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!isThermalIntegrationAvailable(player)) return;

        applyModifier(player, FREEZING_POINT, COLD_MODIFIER_ID,
            "worldsbeyond_cloak_cold_resistance", 0.0D);
        applyModifier(player, BURNING_POINT, HEAT_MODIFIER_ID,
            "worldsbeyond_cloak_heat_resistance", 0.0D);
    }

    private static boolean isThermalIntegrationAvailable(Player player) {
        return !player.level().isClientSide() && ModList.get().isLoaded("cold_sweat");
    }

    private static void refreshCloakInsulation(Player player) {
        CloakThermalProfile.Resistance resistance = findEquippedCloakResistance(player);
        double coldModifier = resistance == null ? 0.0D : resistance.freezingPointModifier();
        double heatModifier = resistance == null ? 0.0D : resistance.burningPointModifier();

        applyModifier(player, FREEZING_POINT, COLD_MODIFIER_ID,
            "worldsbeyond_cloak_cold_resistance", coldModifier);
        applyModifier(player, BURNING_POINT, HEAT_MODIFIER_ID,
            "worldsbeyond_cloak_heat_resistance", heatModifier);
    }

    private static CloakThermalProfile.Resistance findEquippedCloakResistance(Player player) {
        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        List<EquippedCloakProfile> equippedProfiles = new ArrayList<>();

        if (curios != null) {
            for (SlotResult result : curios.findCurios(CapesAndCloaksCuriosCompat::isCloak)) {
                ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(result.stack().getItem());
                if (itemId == null) continue;

                CloakThermalProfile.Resistance profile =
                    CloakThermalProfile.forRegistryPath(itemId.getPath());
                if (profile == null) continue;

                String slotId = result.slotContext().identifier();
                // Wardrobe-selected body garments are visual-only; their lining and
                // thermal profile become active again if the item is moved to a functional slot.
                if ("body".equals(slotId) && CloakWardrobeService.isAppearanceOnly(result.stack())) continue;
                equippedProfiles.add(new EquippedCloakProfile(
                    slotPriority(slotId), CloakLiningData.withLining(profile, result.stack())));
            }
        }

        // Any cloak worn in the chest slot gets its own profile. This includes
        // gliding transformations regardless of whether they use a separate ID.
        ItemStack chestItem = player.getItemBySlot(EquipmentSlot.CHEST);
        if (CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(chestItem)) {
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(chestItem.getItem());
            if (itemId != null) {
                CloakThermalProfile.Resistance profile =
                    CloakThermalProfile.forRegistryPath(itemId.getPath());
                if (profile != null) {
                    equippedProfiles.add(new EquippedCloakProfile(3, CloakLiningData.withLining(profile, chestItem)));
                }
            }
        }

        if (equippedProfiles.isEmpty()) return null;

        // A chest-slot cloak is the active outer garment and wins over a
        // cosmetic Curios cloak. Otherwise: Worlds Beyond slot > official body > other Curios.
        int preferredSlot = equippedProfiles.stream()
            .mapToInt(EquippedCloakProfile::slotPriority).max().orElse(0);

        List<CloakThermalProfile.Resistance> preferredProfiles = equippedProfiles.stream()
            .filter(profile -> profile.slotPriority() == preferredSlot)
            .map(EquippedCloakProfile::resistance)
            .toList();

        return CloakThermalProfile.strongestSingleProfile(preferredProfiles);
    }

    private static int slotPriority(String slotId) {
        if (CapesAndCloaksCuriosCompat.SLOT_ID.equals(slotId)) return 2;
        if ("body".equals(slotId)) return 1;
        return 0;
    }

    private record EquippedCloakProfile(
        int slotPriority,
        CloakThermalProfile.Resistance resistance) {}

    private static void applyModifier(Player player, ResourceLocation attributeId,
                                      UUID modifierId, String name, double amount) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(attributeId);
        if (attribute == null) return;

        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;

        AttributeModifier existing = instance.getModifier(modifierId);
        if (amount <= 0.0D) {
            if (existing != null) instance.removeModifier(modifierId);
            return;
        }

        if (existing != null
            && existing.getAmount() == amount
            && existing.getOperation() == AttributeModifier.Operation.ADDITION) {
            return;
        }
        if (existing != null) instance.removeModifier(modifierId);
        instance.addTransientModifier(new AttributeModifier(
            modifierId, name, amount, AttributeModifier.Operation.ADDITION));
    }
}
