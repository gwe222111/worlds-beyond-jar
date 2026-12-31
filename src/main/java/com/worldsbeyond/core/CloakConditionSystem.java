package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.Map;

/** Server-side cloak weathering, travel wear and equipped-cloak selection. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CloakConditionSystem {
    private CloakConditionSystem() {}

    /** Toggles the persisted state to match Capes & Cloaks' native H-key hood action. */
    public static HoodToggleResult toggleHood(Player player) {
        if (player == null) return HoodToggleResult.NO_CLOAK;
        ItemStack cloak = findFunctionalCloak(player);
        if (cloak.isEmpty()) return HoodToggleResult.NO_CLOAK;
        if (!CapesAndCloaksCuriosCompat.supportsHood(cloak)) return HoodToggleResult.NO_HOOD;

        CloakConditionData.State state = CloakConditionData.read(cloak);
        boolean raised = !state.hoodRaised();
        CloakConditionData.write(cloak, state.withHoodRaised(raised));
        return raised ? HoodToggleResult.RAISED : HoodToggleResult.LOWERED;
    }

    public enum HoodToggleResult {
        NO_CLOAK, NO_HOOD, RAISED, LOWERED
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide()
            || player.tickCount % 20 != 0) return;

        ItemStack cloak = findFunctionalCloak(player);
        if (cloak.isEmpty()) return;
        var id = ForgeRegistries.ITEMS.getKey(cloak.getItem());
        if (id == null) return;

        BlockPos head = BlockPos.containing(player.getX(),
            player.getY() + player.getBbHeight(), player.getZ());
        boolean raining = player.level().isRainingAt(head);
        boolean submerged = player.isInWater();
        boolean needsDrying = CloakConditionData.read(cloak).wetness() > 0;
        boolean nearFire = needsDrying && isNearFire(player);
        boolean moving = player.onGround()
            && player.getDeltaMovement().horizontalDistanceSqr() > 0.0025D;
        CloakConditionData.tick(cloak, id.getPath(), raining, submerged, nearFire, moving);
    }

    /**
     * Quiet fabrics reduce hostile mob acquisition range while the wearer is sneaking.
     * This is a soft detection reduction, not invisibility or a guaranteed disengage.
     */
    @SubscribeEvent
    public static void reduceMobDetectionThroughQuietCloaks(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)
            || !(event.getNewTarget() instanceof Player player)
            || !player.isCrouching() || player.isInvisible() || player.isSpectator()) return;

        ItemStack cloak = findFunctionalCloak(player);
        if (cloak.isEmpty()) return;
        var id = ForgeRegistries.ITEMS.getKey(cloak.getItem());
        if (id == null) return;

        int quietness = CloakConditionData.weatherStats(
            id.getPath(), CloakConditionData.read(cloak)).silence();
        if (quietness <= 0) return;
        var followRangeAttribute = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (followRangeAttribute == null) return;
        double followRange = followRangeAttribute.getValue();
        double reducedRange = Math.max(2.0D,
            followRange * CloakConditionData.detectionRangeMultiplier(quietness));
        if (mob.distanceToSqr(player) > reducedRange * reducedRange) {
            event.setNewTarget(null);
        }
    }

    @SubscribeEvent
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()
            || event.getAmount() <= 0.0F) return;
        ItemStack cloak = findFunctionalCloak(player);
        if (cloak.isEmpty()) return;
        int wear = Math.max(1, Math.min(3, (int) Math.ceil(event.getAmount() / 6.0F)));
        CloakConditionData.addWear(cloak, wear);
    }

    /** Returns the same highest-priority functional cloak used by the thermal bridge. */
    public static ItemStack findFunctionalCloak(Player player) {
        if (player == null) return ItemStack.EMPTY;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(chest)
            && !CloakWardrobeService.isAppearanceOnly(chest)) return chest;

        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null) return ItemStack.EMPTY;
        ItemStack best = ItemStack.EMPTY;
        int bestPriority = -1;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Map.Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            String slotId = entry.getKey();
            int priority = CapesAndCloaksCuriosCompat.SLOT_ID.equals(slotId) ? 2
                : "body".equals(slotId) ? 1 : 0;
            ICurioStacksHandler handler = entry.getValue();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack candidate = handler.getStacks().getStackInSlot(slot);
                if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(candidate)
                    || CloakWardrobeService.isAppearanceOnly(candidate)) continue;
                double score = CloakTemperatureCompat.combinedProfileScore(candidate);
                if (best.isEmpty() || priority > bestPriority
                    || (priority == bestPriority && score > bestScore)) {
                    best = candidate;
                    bestPriority = priority;
                    bestScore = score;
                }
            }
        }
        return best;
    }

    private static boolean isNearFire(Player player) {
        BlockPos origin = player.blockPosition();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    var state = player.level().getBlockState(origin.offset(dx, dy, dz));
                    if (state.is(net.minecraft.world.level.block.Blocks.CAMPFIRE)
                        || state.is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE)
                        || state.is(net.minecraft.world.level.block.Blocks.FIRE)
                        || state.is(net.minecraft.world.level.block.Blocks.SOUL_FIRE)) return true;
                }
            }
        }
        return false;
    }
}
