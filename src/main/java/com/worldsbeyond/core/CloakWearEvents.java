package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Combat wear and simple field repair for functional Capes & Cloaks items. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CloakWearEvents {
    private CloakWearEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damageCloakInCombat(LivingDamageEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)
            || event.getAmount() <= 0.0F) return;
        // Only attacker/projectile damage counts as combat wear. Falls, fire, poison and drowning do not.
        if (event.getSource().getEntity() == null && event.getSource().getDirectEntity() == null) return;
        CloakDurabilityService.damageEquipped(player, CloakDurabilityRules.COMBAT_WEAR);
    }

    /** One string repairs 25 points; the cloak is held in the main hand and string in the offhand. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void repairCloakWithString(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND
            || !(event.getEntity() instanceof ServerPlayer player)) return;

        ItemStack cloak = event.getItemStack();
        ItemStack string = player.getOffhandItem();
        if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(cloak)
            || string.isEmpty() || !string.is(Items.STRING)) return;

        int current = CloakDurabilityService.remaining(cloak);
        if (current >= CloakDurabilityRules.MAX_DURABILITY) return;

        event.setCanceled(true);
        if (!player.getAbilities().instabuild) string.shrink(1);
        int repaired = CloakDurabilityService.repair(cloak, CloakDurabilityRules.STRING_REPAIR);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        player.displayClientMessage(Component.literal(
            "Плащ починен: " + repaired + "/" + CloakDurabilityRules.MAX_DURABILITY + " прочности."), true);
    }
}
