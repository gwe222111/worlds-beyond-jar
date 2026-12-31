package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-authoritative ownership, rank progression and recovery for patron artifacts. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineArtifactSystem {
    public static final String ITEM_TIER_KEY = "WorldsBeyondArtifactTier";
    private static final String ROOT_KEY = "WorldsBeyondDivineArtifacts";
    private static final String GRANTED_TIER_KEY = "GrantedTier";
    private static final String PENDING_RESTORE_KEY = "PendingRespawnRestore";
    private static final int FIRST_REWARD_LEVEL = 5;
    private static final int MAX_TIER = 8;

    private DivineArtifactSystem() {}

    /**
     * Eight artifact ranks are spread across the full 364-level Divine Path.
     * The first awakening remains at level 5; the true form arrives at level 364.
     */
    public static int tierForLevel(int level) {
        if (level < FIRST_REWARD_LEVEL) return 0;
        int progress = Math.max(0, Math.min(DivineProgress.MAX_LEVEL - FIRST_REWARD_LEVEL,
            level - FIRST_REWARD_LEVEL));
        return Math.min(MAX_TIER, 1
            + (int) ((long) progress * (MAX_TIER - 1)
                / (DivineProgress.MAX_LEVEL - FIRST_REWARD_LEVEL)));
    }

    /** First Divine Path level at which a given artifact rank is reached. */
    public static int levelForTier(int tier) {
        int bounded = Math.max(1, Math.min(MAX_TIER, tier));
        int rankOffset = bounded - 1;
        int span = DivineProgress.MAX_LEVEL - FIRST_REWARD_LEVEL;
        int milestones = MAX_TIER - 1;
        int progress = (rankOffset * span + milestones - 1) / milestones;
        return FIRST_REWARD_LEVEL + progress;
    }

    /** Next level milestone, or 0 when the artifact already has its true form. */
    public static int nextTierLevel(int currentTier) {
        return currentTier >= MAX_TIER ? 0 : levelForTier(Math.max(1, currentTier + 1));
    }

    private static net.minecraft.nbt.CompoundTag data(ServerPlayer player) {
        net.minecraft.nbt.CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT_KEY, net.minecraft.nbt.CompoundTag.TAG_COMPOUND)) {
            root.put(ROOT_KEY, new net.minecraft.nbt.CompoundTag());
        }
        return root.getCompound(ROOT_KEY);
    }

    public static int getGrantedTier(ServerPlayer player) {
        return Math.max(0, Math.min(MAX_TIER, data(player).getInt(GRANTED_TIER_KEY)));
    }

    public static int getItemTier(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return 0;
        return Math.max(0, Math.min(MAX_TIER, stack.getTag().getInt(ITEM_TIER_KEY)));
    }

    /** Called after a path level changes, on login, or after a patron is selected. */
    public static int updateForProgress(ServerPlayer player) {
        if (!DivineProgress.hasPatron(player)) return 0;
        int reached = tierForLevel(DivineProgress.getPathLevel(player));
        if (reached <= 0) return 0;

        int previous = getGrantedTier(player);
        if (reached <= previous) {
            updateOwnedStacks(player, WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player)), previous);
            return 0;
        }

        data(player).putInt(GRANTED_TIER_KEY, reached);
        Item relic = WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player));
        if (relic != null) {
            // The first awakening creates the item. Later ranks update an inventory copy only;
            // a relic stored in a chest is not replaced by a duplicate when the path levels up.
            if (previous == 0) grantOrUpgrade(player, relic, reached);
            else updateOwnedStacks(player, relic, reached);
        }

        DivineArtifactCatalog.Artifact artifact =
            DivineArtifactCatalog.byDeityId(DivineProgress.getPatron(player));
        String name = artifact == null ? "реликвия покровителя" : artifact.name();
        player.sendSystemMessage(Component.literal("Божественный артефакт пробуждён: "
            + name + ". Ранг " + reached + "/" + MAX_TIER + "."));
        if (reached == MAX_TIER) {
            player.sendSystemMessage(Component.literal(
                "Артефакт достиг истинной формы. Его сила полностью раскрыта."));
        }
        return reached - previous;
    }

    private static void grantOrUpgrade(ServerPlayer player, Item relic, int tier) {
        boolean found = updateOwnedStacks(player, relic, tier);
        if (found) return;

        ItemStack stack = new ItemStack(relic);
        stack.getOrCreateTag().putInt(ITEM_TIER_KEY, tier);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static boolean updateOwnedStacks(ServerPlayer player, Item relic, int tier) {
        boolean found = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(relic)) {
                stack.getOrCreateTag().putInt(ITEM_TIER_KEY, tier);
                found = true;
            }
        }
        return found;
    }

    /** Ensures a held relic reflects the server-owned rank, never a client-supplied rank. */
    public static int synchronizeHeldStack(ServerPlayer player, ItemStack stack) {
        if (!DivineProgress.hasPatron(player)) return 0;
        DivineArtifactCatalog.Artifact artifact =
            DivineArtifactCatalog.byRelicItemId(net.minecraftforge.registries.ForgeRegistries.ITEMS
                .getKey(stack.getItem()).getPath());
        if (artifact == null || !artifact.deityId().equals(DivineProgress.getPatron(player))) return 0;
        int tier = getGrantedTier(player);
        if (tier > 0) stack.getOrCreateTag().putInt(ITEM_TIER_KEY, tier);
        return tier;
    }

    /** Returns the authoritative rank only while the selected patron's relic is held. */
    public static int getHeldArtifactTier(ServerPlayer player) {
        if (!DivineProgress.hasPatron(player)) return 0;
        Item relic = WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player));
        if (relic == null) return 0;
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(relic)) return synchronizeHeldStack(player, mainHand);
        ItemStack offHand = player.getOffhandItem();
        if (offHand.is(relic)) return synchronizeHeldStack(player, offHand);
        return 0;
    }

    public static boolean hasArtifactInInventory(ServerPlayer player) {
        if (!DivineProgress.hasPatron(player)) return false;
        Item relic = WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player));
        if (relic == null) return false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(relic)) return true;
        }
        return false;
    }

    /** Manual recovery for a discarded or otherwise lost artifact; never duplicates an inventory copy. */
    public static boolean claim(ServerPlayer player) {
        updateForProgress(player);
        int tier = getGrantedTier(player);
        if (tier <= 0 || !DivineProgress.hasPatron(player)) return false;
        Item relic = WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player));
        if (relic == null) return false;
        grantOrUpgrade(player, relic, tier);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        updateForProgress(player);
        net.minecraft.nbt.CompoundTag artifactData = data(player);
        boolean restoreDroppedArtifact = artifactData.getBoolean(PENDING_RESTORE_KEY);
        artifactData.remove(PENDING_RESTORE_KEY);
        if (restoreDroppedArtifact && getGrantedTier(player) > 0
            && !hasArtifactInInventory(player)) {
            Item relic = WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player));
            if (relic != null) grantOrUpgrade(player, relic, getGrantedTier(player));
        }
    }

    /**
     * A full Divine Path respec also returns the bound artifact to its dormant
     * state. The same relic item remains owned and will awaken again at level 5.
     */
    public static void resetForAttributeRefund(ServerPlayer player) {
        data(player).putInt(GRANTED_TIER_KEY, 0);
        if (!DivineProgress.hasPatron(player)) return;
        Item relic = WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player));
        if (relic == null) return;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(relic)) stack.getOrCreateTag().putInt(ITEM_TIER_KEY, 0);
        }
    }

    /** The bound artifact is restored only when its death drop was intercepted. */
    @SubscribeEvent
    public static void onPlayerDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !DivineProgress.hasPatron(player)) return;
        Item relic = WorldsBeyondItems.deityRelic(DivineProgress.getPatron(player));
        if (relic == null) return;
        boolean intercepted = event.getDrops().removeIf(drop -> drop.getItem().is(relic));
        if (intercepted) data(player).putBoolean(PENDING_RESTORE_KEY, true);
    }
    /** Artisan relic passives are triggered by actual server-side block breaks. */
    @SubscribeEvent
    public static void onHeldArtifactBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        int tier = getHeldArtifactTier(player);
        if (tier > 0) DivineArtifactPowerCatalog.applyOnBlockBreak(player, tier);
    }

    /** A held patron relic may proc its personal offensive blessing on a successful hit. */
    @SubscribeEvent
    public static void onHeldArtifactAttack(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
            || player.level().isClientSide()) return;
        int tier = getHeldArtifactTier(player);
        if (tier <= 0) return;
        float multiplier = DivineArtifactPowerCatalog.applyOnHit(player, tier, event.getEntity());
        if (multiplier > 1.0F) event.setAmount(event.getAmount() * multiplier);
    }

    /** Defensive relics answer a hit with a short, internally cooled ward. */
    @SubscribeEvent
    public static void onHeldArtifactHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
            || player.level().isClientSide()) return;
        int tier = getHeldArtifactTier(player);
        if (tier > 0) DivineArtifactPowerCatalog.applyOnHurt(player, tier);
    }

    /** Recovery-oriented relics reward defeating hostile enemies. */
    @SubscribeEvent
    public static void onHeldArtifactKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
            || player.level().isClientSide()) return;
        int tier = getHeldArtifactTier(player);
        if (tier > 0) DivineArtifactPowerCatalog.applyOnKill(player, tier);
    }

    /** Applies the bound relic's unique passive while it is held in either hand. */
    @SubscribeEvent
    public static void onHeldArtifactPassiveTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
            || player.level().isClientSide() || player.tickCount % 40 != 0) return;
        int tier = getHeldArtifactTier(player);
        if (tier > 0) DivineArtifactPowerCatalog.applyHeldPassive(player, tier);
    }

}
