package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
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
 * Optional Cold Sweat bridge. A cloak's theme selects a modest cold-and-heat
 * resistance profile while it is worn in any supported Curios slot.
 *
 * CurioChangeEvent reconciles equipment changes; the periodic player tick is a
 * low-frequency recovery path for login, clone, or third-party inventory edits.
 * Cold Sweat is accessed only through registered attributes, so it remains optional.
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

    /**
     * Curios posts this event when its inventory state changes (including login
     * and entity cloning). It is server-side and may fire for unrelated slots.
     */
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
     * Reconcile every second as a safety net for unusual inventory mutations
     * that do not produce a CurioChangeEvent.
     */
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
        if (curios == null) return null;

        List<EquippedCloakProfile> equippedProfiles = new ArrayList<>();
        for (SlotResult result : curios.findCurios(CapesAndCloaksCuriosCompat::isCloak)) {
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(result.stack().getItem());
            if (itemId == null) continue;

            CloakThermalProfile.Resistance resistance =
                CloakThermalProfile.forRegistryPath(itemId.getPath());
            if (resistance == null) continue;

            String slotId = result.slotContext().identifier();
            equippedProfiles.add(new EquippedCloakProfile(
                slotPriority(slotId), resistance));
        }

        if (equippedProfiles.isEmpty()) return null;

        // The dedicated Worlds Beyond slot is authoritative. The official Capes & Cloaks
        // body slot is a rendering-compatible fallback; other Curios slots are last resort.
        int preferredSlot = equippedProfiles.stream()
            .mapToInt(EquippedCloakProfile::slotPriority).max().orElse(0);

        List<CloakThermalProfile.Resistance> preferredProfiles = equippedProfiles.stream()
            .filter(profile -> profile.slotPriority() == preferredSlot)
            .map(EquippedCloakProfile::resistance)
            .toList();

        // Never stack two profiles, even if a cloak is also present in another Curios slot.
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
