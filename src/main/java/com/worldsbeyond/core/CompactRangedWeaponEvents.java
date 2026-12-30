package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.Optional;

/**
 * Server-authoritative middle-mouse use bridge for compact vanilla and Eternal Tales bows/crossbows.
 * While charging, the exact Curios ItemStack is temporarily moved to the offhand so
 * Eternal Tales keeps control of its native use, charge, release and projectile logic.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CompactRangedWeaponEvents {
    private static final String ACTIVE = "WorldsBeyondCompactRangedActive";
    private static final String SLOT_INDEX = "WorldsBeyondCompactRangedSlotIndex";
    private static final String WEAPON_SNAPSHOT = "WorldsBeyondCompactRangedSnapshot";
    private static final String SAVED_OFFHAND = "WorldsBeyondCompactRangedSavedOffhand";
    private static final String SPEED_REMAINDER = "WorldsBeyondCompactRangedSpeedRemainder";
    private static final String LAST_INPUT_TICK = "WorldsBeyondCompactRangedLastInputTick";
    private static final String PROJECTILE_MARKER = "WorldsBeyondCompactRangedProjectile";
    private static final String PROJECTILE_DAMAGE = "WorldsBeyondCompactRangedDamageMultiplier";
    private static final int MIN_PRESS_INTERVAL_TICKS = 2;

    private CompactRangedWeaponEvents() {}

    public static void handleInput(ServerPlayer player, boolean pressed) {
        if (player == null) return;
        if (pressed) {
            CompoundTag data = player.getPersistentData();
            int lastTick = data.getInt(LAST_INPUT_TICK);
            if (data.contains(LAST_INPUT_TICK)
                && player.tickCount - lastTick < MIN_PRESS_INTERVAL_TICKS) {
                return;
            }
            data.putInt(LAST_INPUT_TICK, player.tickCount);
            beginUse(player);
        } else {
            // Release packets are never rate-limited: a lost release would leave the bow drawn.
            releaseUse(player);
        }
    }

    private static void beginUse(ServerPlayer player) {
        CompoundTag playerData = player.getPersistentData();
        if (playerData.getBoolean(ACTIVE) || player.isUsingItem() || player.isSpectator()) return;
        if (!WeaponSheathService.isWeapon(player.getMainHandItem())) {
            player.sendSystemMessage(Component.literal(
                "Возьми другое оружие в основную руку, чтобы использовать компактный лук или арбалет."));
            return;
        }

        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) {
            player.sendSystemMessage(Component.literal(
                "Для компактного оружия требуется инвентарь Curios."));
            return;
        }
        Optional<ICurioStacksHandler> optionalHands =
            handler.getStacksHandler(CompactRangedCuriosCompat.HANDS_SLOT);
        if (optionalHands.isEmpty()) {
            player.sendSystemMessage(Component.literal(
                "Слот Curios «hands» недоступен. Проверь назначение слота игроку."));
            return;
        }

        IDynamicStackHandler hands = optionalHands.get().getStacks();
        for (int slot = 0; slot < hands.getSlots(); slot++) {
            ItemStack equipped = hands.getStackInSlot(slot);
            if (!CompactRangedCuriosCompat.isCompactRangedWeapon(equipped)) continue;

            ItemStack weapon = equipped.copyWithCount(1);
            ItemStack previousOffhand = player.getOffhandItem().copy();

            // Persist recovery data before removing the Curios stack. If the session is
            // interrupted, login/death/dimension handlers can put both stacks back safely.
            playerData.putBoolean(ACTIVE, true);
            playerData.putInt(SLOT_INDEX, slot);
            playerData.put(WEAPON_SNAPSHOT, weapon.save(new CompoundTag()));
            playerData.putInt(SPEED_REMAINDER, 0);
            if (!previousOffhand.isEmpty()) {
                playerData.put(SAVED_OFFHAND, previousOffhand.save(new CompoundTag()));
            } else {
                playerData.remove(SAVED_OFFHAND);
            }

            handler.setEquippedCurio(CompactRangedCuriosCompat.HANDS_SLOT, slot, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, weapon);

            InteractionResultHolder<ItemStack> result =
                weapon.use(player.level(), player, InteractionHand.OFF_HAND);
            ItemStack returnedStack = result.getObject();
            if (returnedStack != null) {
                player.setItemInHand(InteractionHand.OFF_HAND, returnedStack);
            }

            // Charged crossbows fire immediately; bows and uncharged crossbows stay
            // active until the user releases the middle mouse button.
            if (!result.getResult().consumesAction()
                || !player.isUsingItem()
                || player.getUsedItemHand() != InteractionHand.OFF_HAND) {
                returnToHands(player);
            }
            return;
        }

        player.sendSystemMessage(Component.literal(
            "Надень компактный лук или арбалет в слот Curios «hands»."));
    }

    private static void releaseUse(ServerPlayer player) {
        CompoundTag playerData = player.getPersistentData();
        if (!playerData.getBoolean(ACTIVE)) return;
        if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND) {
            // This intentionally invokes the source ET item's releaseUsing implementation.
            player.releaseUsingItem();
        } else {
            returnToHands(player);
        }
    }

    @SubscribeEvent
    public static void tickPlayer(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player)) return;
        if (!player.getPersistentData().getBoolean(ACTIVE)) return;

        if (!player.isUsingItem() || player.getUsedItemHand() != InteractionHand.OFF_HAND) {
            returnToHands(player);
        }
    }

    /**
     * Recover temporary offhand state whenever the player's current use session is
     * interrupted by a login restore, logout, dimension switch or death. clearActiveItem
     * cancels the draw without firing an unintended arrow during recovery.
     */
    private static void recoverInterruptedUse(ServerPlayer player) {
        if (player == null || !player.getPersistentData().getBoolean(ACTIVE)) return;
        if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND) {
            player.stopUsingItem();
        }
        returnToHands(player);
    }

    @SubscribeEvent
    public static void recoverAfterLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) recoverInterruptedUse(player);
    }

    @SubscribeEvent
    public static void recoverBeforeLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) recoverInterruptedUse(player);
    }

    @SubscribeEvent
    public static void recoverAfterDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) recoverInterruptedUse(player);
    }

    @SubscribeEvent
    public static void recoverBeforeDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) recoverInterruptedUse(player);
    }

    /** Extra duration ticks are removed cumulatively at exactly a 15% rate. */
    @SubscribeEvent
    public static void accelerateUse(LivingEntityUseItemEvent.Tick event) {
        if (!CompactRangedCuriosCompat.isCompactRangedWeapon(event.getItem())) return;
        CompoundTag data = event.getEntity().getPersistentData();
        int remainder = data.getInt(SPEED_REMAINDER);
        if (CompactRangedWeaponProfile.consumeExtraUseTick(remainder)) {
            event.setDuration(Math.max(0, event.getDuration() - 1));
        }
        data.putInt(SPEED_REMAINDER,
            CompactRangedWeaponProfile.nextUseTickRemainder(remainder));
    }

    @SubscribeEvent
    public static void resetUseAcceleration(LivingEntityUseItemEvent.Stop event) {
        if (CompactRangedCuriosCompat.isCompactRangedWeapon(event.getItem())) {
            event.getEntity().getPersistentData().remove(SPEED_REMAINDER);
        }
    }

    @SubscribeEvent
    public static void resetUseAcceleration(LivingEntityUseItemEvent.Finish event) {
        if (CompactRangedCuriosCompat.isCompactRangedWeapon(event.getItem())) {
            event.getEntity().getPersistentData().remove(SPEED_REMAINDER);
        }
    }

    /** Show the compact weapon's balance profile even when the source mod owns the item. */
    @SubscribeEvent
    public static void addCompactWeaponTooltip(ItemTooltipEvent event) {
        if (!CompactRangedWeaponProfile.isCompact(event.getItemStack())
            || !CompactRangedCuriosCompat.isSupportedRangedWeapon(event.getItemStack().getItem())) {
            return;
        }
        event.getToolTip().add(Component.translatable(
            "tooltip.worldsbeyond.compact_ranged.title").withStyle(ChatFormatting.GOLD));
        event.getToolTip().add(Component.translatable(
            "tooltip.worldsbeyond.compact_ranged.damage", 20).withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable(
            "tooltip.worldsbeyond.compact_ranged.speed", 15).withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Component.translatable(
            "tooltip.worldsbeyond.compact_ranged.control").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Mark projectiles at spawn time, before the weapon stack leaves the offhand. */
    @SubscribeEvent
    public static void markCompactProjectile(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Projectile projectile)) {
            return;
        }
        Entity owner = projectile.getOwner();
        if (!(owner instanceof ServerPlayer player)
            || !player.getPersistentData().getBoolean(ACTIVE)
            || !CompactRangedCuriosCompat.isCompactRangedWeapon(player.getOffhandItem())) return;

        CompoundTag data = projectile.getPersistentData();
        data.putBoolean(PROJECTILE_MARKER, true);
        data.putDouble(PROJECTILE_DAMAGE, CompactRangedWeaponProfile.DAMAGE_MULTIPLIER);
    }

    /** Every hit from a compact projectile is scaled, including piercing multi-target hits. */
    @SubscribeEvent
    public static void scaleCompactProjectileDamage(LivingHurtEvent event) {
        Entity direct = event.getSource().getDirectEntity();
        if (!(direct instanceof Projectile projectile)) return;
        CompoundTag data = projectile.getPersistentData();
        if (!data.getBoolean(PROJECTILE_MARKER)) return;

        double multiplier = data.contains(PROJECTILE_DAMAGE)
            ? data.getDouble(PROJECTILE_DAMAGE) : CompactRangedWeaponProfile.DAMAGE_MULTIPLIER;
        if (!Double.isFinite(multiplier) || multiplier <= 0.0D) return;
        event.setAmount((float) (event.getAmount() * Math.min(1.0D, multiplier)));
    }

    private static void returnToHands(ServerPlayer player) {
        CompoundTag playerData = player.getPersistentData();
        if (!playerData.getBoolean(ACTIVE)) return;

        ItemStack currentOffhand = player.getOffhandItem().copy();
        ItemStack snapshot = playerData.contains(WEAPON_SNAPSHOT)
            ? ItemStack.of(playerData.getCompound(WEAPON_SNAPSHOT).copy())
            : ItemStack.EMPTY;
        ItemStack savedOffhand = playerData.contains(SAVED_OFFHAND)
            ? ItemStack.of(playerData.getCompound(SAVED_OFFHAND).copy())
            : ItemStack.EMPTY;

        // Prefer the live stack so ET's charge state/NBT is retained. The saved
        // snapshot is the fallback if the active stack was removed or corrupted.
        boolean currentIsCompactWeapon = CompactRangedWeaponProfile.isCompact(currentOffhand)
            && !snapshot.isEmpty() && currentOffhand.getItem() == snapshot.getItem();
        ItemStack weapon = currentIsCompactWeapon ? currentOffhand : snapshot;
        if (!weapon.isEmpty()) {
            weapon.getOrCreateTag().putBoolean(
                CompactRangedWeaponProfile.COMPACT_NBT_TAG, true);
        }

        boolean currentIsSavedOffhand = !currentOffhand.isEmpty() && !savedOffhand.isEmpty()
            && ItemStack.isSameItemSameTags(currentOffhand, savedOffhand);
        if (!currentOffhand.isEmpty() && !currentIsCompactWeapon && !currentIsSavedOffhand) {
            if (!player.getInventory().add(currentOffhand.copy())) {
                player.drop(currentOffhand.copy(), false);
            }
        }
        player.setItemInHand(InteractionHand.OFF_HAND, savedOffhand);

        boolean returnedToCurios = false;
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler != null && !weapon.isEmpty()) {
            ICurioStacksHandler stacksHandler = handler.getStacksHandler(
                CompactRangedCuriosCompat.HANDS_SLOT).orElse(null);
            if (stacksHandler != null) {
                IDynamicStackHandler hands = stacksHandler.getStacks();
                int originalSlot = playerData.getInt(SLOT_INDEX);
                if (originalSlot >= 0 && originalSlot < hands.getSlots()
                    && hands.getStackInSlot(originalSlot).isEmpty()) {
                    handler.setEquippedCurio(CompactRangedCuriosCompat.HANDS_SLOT, originalSlot, weapon);
                    returnedToCurios = true;
                } else {
                    for (int slot = 0; slot < hands.getSlots(); slot++) {
                        if (hands.getStackInSlot(slot).isEmpty()) {
                            handler.setEquippedCurio(CompactRangedCuriosCompat.HANDS_SLOT, slot, weapon);
                            returnedToCurios = true;
                            break;
                        }
                    }
                }
            }
        }
        if (!returnedToCurios && !weapon.isEmpty()) {
            if (!player.getInventory().add(weapon)) player.drop(weapon, false);
        }

        playerData.remove(ACTIVE);
        playerData.remove(SLOT_INDEX);
        playerData.remove(WEAPON_SNAPSHOT);
        playerData.remove(SAVED_OFFHAND);
        playerData.remove(SPEED_REMAINDER);
        playerData.remove(LAST_INPUT_TICK);
    }
}
