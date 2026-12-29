package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.UUID;

/**
 * Optional Cold Sweat bridge. Wearing a Capes & Cloaks cape in Curios slightly
 * widens the player's comfortable temperature range in both directions.
 *
 * No Cold Sweat classes are linked at compile time, so the mod remains optional.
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

    private CloakTemperatureCompat() {}

    @SubscribeEvent
    public static void updateCloakInsulation(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide()
            || player.tickCount % 20 != 0) {
            return;
        }

        // Do not link or require Cold Sweat when it is absent from the pack.
        if (!ModList.get().isLoaded("cold_sweat")) return;

        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        boolean wearingCloak = curios != null
            && curios.findFirstCurio(CapesAndCloaksCuriosCompat::isCloak).isPresent();

        applyModifier(player, FREEZING_POINT, COLD_MODIFIER_ID,
            "worldsbeyond_cloak_cold_resistance", -0.15D, wearingCloak);
        applyModifier(player, BURNING_POINT, HEAT_MODIFIER_ID,
            "worldsbeyond_cloak_heat_resistance", 0.15D, wearingCloak);
    }

    private static void applyModifier(Player player, ResourceLocation attributeId,
                                      UUID modifierId, String name, double amount,
                                      boolean enabled) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(attributeId);
        if (attribute == null) return;

        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;

        AttributeModifier existing = instance.getModifier(modifierId);
        if (enabled) {
            if (existing == null) {
                instance.addTransientModifier(new AttributeModifier(
                    modifierId, name, amount, AttributeModifier.Operation.ADDITION));
            }
        } else if (existing != null) {
            instance.removeModifier(modifierId);
        }
    }
}
