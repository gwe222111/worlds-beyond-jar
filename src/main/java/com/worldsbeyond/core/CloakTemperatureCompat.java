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
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.UUID;

/**
 * Optional Cold Sweat bridge. A cloak's material/theme selects a modest
 * cold-and-heat resistance profile while it is worn in Curios.
 *
 * Cold Sweat is accessed only through its registered attributes, so it remains
 * optional and is never loaded as a compile-time dependency.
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

    private static final boolean COLD_SWEAT_LOADED =
        ModList.get().isLoaded("cold_sweat");

    private CloakTemperatureCompat() {}

    @SubscribeEvent
    public static void updateCloakInsulation(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (!COLD_SWEAT_LOADED || event.phase != TickEvent.Phase.END
            || player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }

        CloakThermalProfile.Resistance resistance = findEquippedCloakResistance(player);
        double coldModifier = resistance == null ? 0.0D : resistance.freezingPointModifier();
        double heatModifier = resistance == null ? 0.0D : resistance.burningPointModifier();

        applyModifier(player, FREEZING_POINT, COLD_MODIFIER_ID,
            "worldsbeyond_cloak_cold_resistance", coldModifier);
        applyModifier(player, BURNING_POINT, HEAT_MODIFIER_ID,
            "worldsbeyond_cloak_heat_resistance", heatModifier);
    }

    @SubscribeEvent
    public static void clearCloakInsulationOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!COLD_SWEAT_LOADED || event.getEntity().level().isClientSide()) return;
        Player player = event.getEntity();
        applyModifier(player, FREEZING_POINT, COLD_MODIFIER_ID,
            "worldsbeyond_cloak_cold_resistance", 0.0D);
        applyModifier(player, BURNING_POINT, HEAT_MODIFIER_ID,
            "worldsbeyond_cloak_heat_resistance", 0.0D);
    }

    private static CloakThermalProfile.Resistance findEquippedCloakResistance(Player player) {
        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null) return null;

        return curios.findFirstCurio(CapesAndCloaksCuriosCompat::isCloak)
            .map(result -> {
                ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(result.stack().getItem());
                return itemId == null ? null
                    : CloakThermalProfile.forRegistryPath(itemId.getPath());
            })
            .orElse(null);
    }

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
