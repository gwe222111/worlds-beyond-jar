package com.worldsbeyond.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Grants and activates optional Hazen 'N Stuff patron loadouts without changing relics. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineEquipmentSystem {
    public static final int REWARD_LEVEL = 75;
    public static final int EFFECT_LEVEL = 80;
    static final int EFFECT_REFRESH_INTERVAL_TICKS = 10;
    static final int EFFECT_DURATION_TICKS = 20;
    private static final String ROOT_KEY = "WorldsBeyondDivineEquipment";
    private static final String ITEM_DEITY_KEY = "WorldsBeyondDivineDeity";
    private static final String ITEM_REWARD_KEY = "WorldsBeyondDivineReward";

    private DivineEquipmentSystem() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        // Refresh twice per second; a removed loadout or changed patron loses its blessing within one second.
        if (!shouldRefreshEffectsAtTick(player.tickCount) || !DivineProgress.hasPatron(player)) return;
        String deityId = DivineProgress.getPatron(player);
        DivineEquipmentCatalog.Reward reward = DivineEquipmentCatalog.byDeityId(deityId);
        if (reward == null) return;

        tryGrantReward(player, reward);
        int pathLevel = DivineProgress.getPathLevel(player);
        if (pathLevel >= EFFECT_LEVEL && isLoadoutActive(player, reward)) {
            applyLoadoutEffects(player, reward, pathLevel);
        }
    }

    private static void tryGrantReward(ServerPlayer player, DivineEquipmentCatalog.Reward reward) {
        if (DivineProgress.getPathLevel(player) < REWARD_LEVEL || !ModList.get().isLoaded("hazennstuff")) return;
        CompoundTag data = data(player);
        if (data.getBoolean("Granted_" + reward.deityId())) return;

        // Recover safely if inventory contents were saved but the claim flag was not.
        // Scan all player inventory slots, including equipped armor and offhand.
        Set<String> alreadyPresent = presentRewardItems(player, reward);
        List<String> missingItemIds = missingItemIds(reward.itemIds(), alreadyPresent);
        if (missingItemIds.isEmpty()) {
            data.putBoolean("Granted_" + reward.deityId(), true);
            return;
        }

        List<ItemStack> stacks = new ArrayList<>(missingItemIds.size());
        for (String itemId : missingItemIds) {
            ResourceLocation id = new ResourceLocation("hazennstuff", itemId);
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item == null || item == Items.AIR) return;

            ItemStack stack = new ItemStack(item);
            CompoundTag tag = stack.getOrCreateTag();
            tag.putString(ITEM_DEITY_KEY, reward.deityId());
            tag.putString(ITEM_REWARD_KEY, reward.rewardId());
            stacks.add(stack);
        }

        // Simulate every missing insertion before writing; no new partial set is delivered.
        if (!insertAtomically(player, stacks)) return;
        data.putBoolean("Granted_" + reward.deityId(), true);
        player.sendSystemMessage(Component.literal("Получена божественная награда: "
            + reward.displayName() + ". Её сила пробудится на " + EFFECT_LEVEL + " уровне."));
    }

    private static Set<String> presentRewardItems(ServerPlayer player,
            DivineEquipmentCatalog.Reward reward) {
        Set<String> present = new HashSet<>();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            String itemId = matchingRewardItemId(inventory.getItem(slot),
                reward.deityId(), reward.rewardId(), reward.itemIds());
            if (itemId != null) present.add(itemId);
        }
        return present;
    }

    private static String matchingRewardItemId(ItemStack stack, String deityId,
            String rewardId, List<String> expectedItemIds) {
        if (stack.isEmpty() || !stack.hasTag()) return null;
        CompoundTag tag = stack.getTag();
        if (!deityId.equals(tag.getString(ITEM_DEITY_KEY))
            || !rewardId.equals(tag.getString(ITEM_REWARD_KEY))) return null;

        ResourceLocation actual = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (actual == null || !actual.getNamespace().equals("hazennstuff")) return null;
        String path = actual.getPath();
        return expectedItemIds.contains(path) ? path : null;
    }

    /** Returns missing item IDs in catalogue order; safe to use during interrupted-grant recovery. */
    static List<String> missingItemIds(List<String> expectedItemIds, Set<String> presentItemIds) {
        List<String> missing = new ArrayList<>();
        for (String itemId : expectedItemIds) {
            if (!presentItemIds.contains(itemId)) missing.add(itemId);
        }
        return List.copyOf(missing);
    }

    private static boolean insertAtomically(ServerPlayer player, List<ItemStack> additions) {
        List<ItemStack> simulated = new ArrayList<>(36);
        for (int slot = 0; slot < 36; slot++) {
            simulated.add(player.getInventory().getItem(slot).copy());
        }

        for (ItemStack addition : additions) {
            ItemStack remaining = addition.copy();
            for (int slot = 0; slot < simulated.size() && !remaining.isEmpty(); slot++) {
                ItemStack existing = simulated.get(slot);
                if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, remaining)) continue;
                int room = Math.max(0, existing.getMaxStackSize() - existing.getCount());
                int moved = Math.min(room, remaining.getCount());
                if (moved > 0) {
                    existing.grow(moved);
                    remaining.shrink(moved);
                }
            }
            for (int slot = 0; slot < simulated.size() && !remaining.isEmpty(); slot++) {
                if (!simulated.get(slot).isEmpty()) continue;
                int moved = Math.min(remaining.getMaxStackSize(), remaining.getCount());
                ItemStack placed = remaining.copy();
                placed.setCount(moved);
                simulated.set(slot, placed);
                remaining.shrink(moved);
            }
            if (!remaining.isEmpty()) return false;
        }

        for (int slot = 0; slot < simulated.size(); slot++) {
            player.getInventory().setItem(slot, simulated.get(slot));
        }
        player.getInventory().setChanged();
        return true;
    }

    private static boolean isLoadoutActive(ServerPlayer player, DivineEquipmentCatalog.Reward reward) {
        String deityId = reward.deityId();
        if (reward.type() == DivineEquipmentCatalog.RewardType.WEAPON) {
            String itemId = reward.itemIds().get(0);
            return isMarkedItem(player.getMainHandItem(), deityId, reward.rewardId(), itemId)
                || isMarkedItem(player.getOffhandItem(), deityId, reward.rewardId(), itemId);
        }
        return isMarkedItem(player.getItemBySlot(EquipmentSlot.HEAD), deityId, reward.rewardId(), reward.itemIds().get(0))
            && isMarkedItem(player.getItemBySlot(EquipmentSlot.CHEST), deityId, reward.rewardId(), reward.itemIds().get(1))
            && isMarkedItem(player.getItemBySlot(EquipmentSlot.LEGS), deityId, reward.rewardId(), reward.itemIds().get(2))
            && isMarkedItem(player.getItemBySlot(EquipmentSlot.FEET), deityId, reward.rewardId(), reward.itemIds().get(3));
    }

    private static boolean isMarkedItem(ItemStack stack, String deityId, String rewardId, String expectedItemId) {
        if (stack.isEmpty() || !stack.hasTag()) return false;
        if (!deityId.equals(stack.getTag().getString(ITEM_DEITY_KEY))
            || !rewardId.equals(stack.getTag().getString(ITEM_REWARD_KEY))) return false;
        ResourceLocation actual = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return actual != null && actual.getNamespace().equals("hazennstuff")
            && actual.getPath().equals(expectedItemId);
    }

    private static void applyLoadoutEffects(ServerPlayer player,
            DivineEquipmentCatalog.Reward reward, int pathLevel) {
        int amplifier = effectAmplifierForLevel(pathLevel);
        apply(player, toMobEffect(reward.primaryEffect()), EFFECT_DURATION_TICKS, amplifier);
        apply(player, toMobEffect(reward.secondaryEffect()), EFFECT_DURATION_TICKS, amplifier);
    }

    private static MobEffect toMobEffect(DivineEquipmentCatalog.EffectType effect) {
        return switch (effect) {
            case POWER -> MobEffects.DAMAGE_BOOST;
            case GUARD -> MobEffects.DAMAGE_RESISTANCE;
            case SWIFTNESS -> MobEffects.MOVEMENT_SPEED;
            case REGENERATION -> MobEffects.REGENERATION;
            case FIRE_WARD -> MobEffects.FIRE_RESISTANCE;
            case WATER_BREATH -> MobEffects.WATER_BREATHING;
            case NIGHT_SIGHT -> MobEffects.NIGHT_VISION;
            case LEAP -> MobEffects.JUMP;
            case FORTUNE -> MobEffects.LUCK;
            case HASTE -> MobEffects.DIG_SPEED;
            case ABSORPTION -> MobEffects.ABSORPTION;
            case FEATHERFALL -> MobEffects.SLOW_FALLING;
        };
    }

    static boolean shouldRefreshEffectsAtTick(int tickCount) {
        return tickCount >= 0 && tickCount % EFFECT_REFRESH_INTERVAL_TICKS == 0;
    }

    static int effectAmplifierForLevel(int pathLevel) {
        return pathLevel >= DivineProgress.MAX_LEVEL ? 2 : pathLevel >= 211 ? 1 : 0;
    }

    static boolean shouldKeepCurrentEffect(int existingAmplifier, int existingDuration,
            int requestedAmplifier, int requestedDuration) {
        return existingAmplifier > requestedAmplifier
            || (existingAmplifier == requestedAmplifier && existingDuration > requestedDuration);
    }

    private static void apply(ServerPlayer player, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && shouldKeepCurrentEffect(current.getAmplifier(), current.getDuration(),
                amplifier, duration)) return;
        // Keep the HUD icon visible without emitting potion particles around the player.
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, true, false, true));
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT_KEY, CompoundTag.TAG_COMPOUND)) {
            root.put(ROOT_KEY, new CompoundTag());
        }
        return root.getCompound(ROOT_KEY);
    }

}
