package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Persistent, server-authoritative unlocked and equipped title state. */
public final class TitleProgress {
    public static final String ROOT_KEY = "WorldsBeyondTitles";
    private static final String UNLOCKED_KEY = "Unlocked";
    private static final String ACTIVE_KEY = "Active";
    private static final String ORIGINAL_NAME_KEY = "OriginalCustomName";
    private static final String ORIGINAL_NAME_VISIBLE_KEY = "OriginalCustomNameVisible";
    private static final String DISPLAY_BACKUP_KEY = "DisplayBackup";
    private static final String MOB_KILLS_KEY = "HostileKills";
    private static final String ELITE_KILLS_KEY = "EliteKills";
    private static final String BOSS_KILLS_KEY = "BossKills";

    private TitleProgress() {}

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            root.put(ROOT_KEY, new CompoundTag());
        }
        return root.getCompound(ROOT_KEY);
    }

    public static List<String> unlockedIds(ServerPlayer player) {
        ListTag list = data(player).getList(UNLOCKED_KEY, Tag.TAG_STRING);
        List<String> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            String id = list.getString(i);
            if (TitleCatalog.byId(id) != null) result.add(id);
        }
        return List.copyOf(result);
    }

    public static boolean isUnlocked(ServerPlayer player, String id) {
        return id != null && unlockedIds(player).contains(id);
    }

    /** Evaluates every title on the server and persists newly earned IDs exactly once. */
    public static boolean refreshUnlocks(ServerPlayer player) {
        if (player == null) return false;
        CompoundTag tag = data(player);
        ListTag saved = tag.getList(UNLOCKED_KEY, Tag.TAG_STRING);
        Set<String> unlocked = new LinkedHashSet<>();
        for (int i = 0; i < saved.size(); i++) {
            String id = saved.getString(i);
            if (TitleCatalog.byId(id) != null) unlocked.add(id);
        }

        boolean changed = false;
        List<TitleCatalog.Title> newlyUnlocked = new ArrayList<>();
        for (TitleCatalog.Title title : TitleCatalog.all()) {
            if (!unlocked.contains(title.id()) && title.unlockCondition().test(player)) {
                unlocked.add(title.id());
                newlyUnlocked.add(title);
                changed = true;
            }
        }

        if (changed) {
            ListTag updated = new ListTag();
            for (String id : unlocked) updated.add(net.minecraft.nbt.StringTag.valueOf(id));
            tag.put(UNLOCKED_KEY, updated);
            for (TitleCatalog.Title title : newlyUnlocked) {
                Component notice = Component.literal("Новый титул открыт: ")
                    .append(Component.literal(title.name()).withStyle(
                        Style.EMPTY.withColor(TextColor.fromRgb(title.rarity().color()))));
                player.sendSystemMessage(notice);
            }
        }
        return changed;
    }

    /** Record a kill only after the caller has verified that the victim was hostile or elite. */
    public static void recordMobKill(ServerPlayer player, boolean elite, boolean boss) {
        if (player == null) return;
        CompoundTag tag = data(player);
        incrementCounter(tag, MOB_KILLS_KEY);
        if (elite) incrementCounter(tag, ELITE_KILLS_KEY);
        if (boss) incrementCounter(tag, BOSS_KILLS_KEY);
    }

    private static void incrementCounter(CompoundTag tag, String key) {
        tag.putInt(key, Math.min(1_000_000, Math.max(0, tag.getInt(key)) + 1));
    }

    public static int getMobKills(ServerPlayer player) {
        return Math.max(0, data(player).getInt(MOB_KILLS_KEY));
    }

    public static int getEliteKills(ServerPlayer player) {
        return Math.max(0, data(player).getInt(ELITE_KILLS_KEY));
    }

    public static int getBossKills(ServerPlayer player) {
        return Math.max(0, data(player).getInt(BOSS_KILLS_KEY));
    }

    /** Reapply the equipped title's passive profile; never downgrade a stronger existing effect. */
    public static void applyActiveTitleBonus(ServerPlayer player) {
        if (player == null || !player.isAlive()) return;
        TitleCatalog.Title title = TitleCatalog.byId(activeId(player));
        if (title == null) return;
        TitleCatalog.Bonus bonus = title.bonus();
        if (bonus == null) return;
        applyBonusEffect(player, bonus.primaryEffect(), bonus.primaryAmplifier());
        applyBonusEffect(player, bonus.secondaryEffect(), bonus.secondaryAmplifier());
    }

    private static void applyBonusEffect(ServerPlayer player, MobEffect effect, int amplifier) {
        if (effect == null || amplifier < 0) return;
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.getAmplifier() > amplifier) return;
        player.addEffect(new MobEffectInstance(effect, 130, amplifier, true, false, true));
    }

    public static String activeId(ServerPlayer player) {
        String id = data(player).getString(ACTIVE_KEY);
        return TitleCatalog.byId(id) != null && isUnlocked(player, id) ? id : "";
    }

    /** Empty ID unequips. Unknown or locked IDs are rejected. */
    public static boolean setActive(ServerPlayer player, String requestedId) {
        if (player == null || requestedId == null) return false;
        String id = requestedId.trim();
        if (!id.isEmpty() && (TitleCatalog.byId(id) == null || !isUnlocked(player, id))) {
            return false;
        }
        data(player).putString(ACTIVE_KEY, id);
        applyDisplayName(player);
        return true;
    }

    /** Apply the overhead title without permanently replacing another mod's custom name. */
    public static void applyDisplayName(ServerPlayer player) {
        if (player == null) return;
        CompoundTag tag = data(player);
        TitleCatalog.Title title = TitleCatalog.byId(activeId(player));
        if (title == null) {
            restoreOriginalDisplayName(player, tag);
            return;
        }

        if (!tag.getBoolean(DISPLAY_BACKUP_KEY)) {
            Component originalName = player.getCustomName();
            tag.putString(ORIGINAL_NAME_KEY,
                originalName == null ? "" : Component.Serializer.toJson(originalName));
            tag.putBoolean(ORIGINAL_NAME_VISIBLE_KEY, player.isCustomNameVisible());
            tag.putBoolean(DISPLAY_BACKUP_KEY, true);
        }

        Component baseName = originalCustomName(player);
        if (baseName == null) baseName = Component.literal(player.getGameProfile().getName());
        Component display = Component.literal("[" + title.name() + "] ")
            .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(title.rarity().color())))
            .append(baseName);
        player.setCustomName(display);
        player.setCustomNameVisible(true);
        player.refreshTabListName();
    }

    /** Returns the name saved before Worlds Beyond applied a title, without the title prefix. */
    public static Component originalCustomName(ServerPlayer player) {
        if (player == null) return null;
        CompoundTag tag = data(player);
        if (!tag.getBoolean(DISPLAY_BACKUP_KEY)) return null;
        String encodedName = tag.getString(ORIGINAL_NAME_KEY);
        return encodedName.isBlank() ? null : Component.Serializer.fromJson(encodedName);
    }

    private static void restoreOriginalDisplayName(ServerPlayer player, CompoundTag tag) {
        if (!tag.getBoolean(DISPLAY_BACKUP_KEY)) return;

        String encodedName = tag.getString(ORIGINAL_NAME_KEY);
        Component originalName = encodedName.isBlank()
            ? null : Component.Serializer.fromJson(encodedName);
        player.setCustomName(originalName);
        player.setCustomNameVisible(tag.getBoolean(ORIGINAL_NAME_VISIBLE_KEY));
        tag.remove(ORIGINAL_NAME_KEY);
        tag.remove(ORIGINAL_NAME_VISIBLE_KEY);
        tag.remove(DISPLAY_BACKUP_KEY);
        player.refreshTabListName();
    }


    /**
     * A single equipped title grants one modest, themed passive.
     * The effect is refreshed on the server and never stacks with other title bonuses.
     */
    public static void applyTitleBlessing(ServerPlayer player) {
        if (player == null) return;
        String id = activeId(player);
        if (id.isEmpty()) return;

        if (id.startsWith("boss_") || id.equals("floor_20_conqueror")
                || id.equals("floor_30_veteran") || id.equals("floor_40_champion")) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 0, true, false, true));
        } else if (id.startsWith("atlas_") || id.equals("cartographer")) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, true, false, true));
        } else if (id.startsWith("story_")) {
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, 140, 0, true, false, true));
        } else if (id.startsWith("rank_")) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140, 0, true, false, true));
        } else if (id.startsWith("divine_") || id.equals("divine_chosen")
                || id.equals("relic_awakened") || id.equals("divine_core")
                || id.equals("divine_avatar") || id.equals("divine_perfection")) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 140, 0, true, false, true));
        } else if (id.equals("strength_adept")) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 0, true, false, true));
        } else if (id.equals("physique_adept")) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 0, true, false, true));
        } else if (id.equals("agility_adept") || id.equals("woodland_vanguard")) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 0, true, false, true));
        } else if (id.equals("intellect_adept") || id.equals("memory_adept")) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 140, 0, true, false, true));
        } else if (id.equals("charisma_adept")) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140, 0, true, false, true));
        } else if (id.equals("energy_adept")) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 140, 0, true, false, true));
        } else if (id.equals("adventure_adept") || id.equals("atlas_scout")) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 140, 0, true, false, true));
        } else if (id.equals("first_steps")) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 0, true, false, true));
        } else if (id.startsWith("floor_")) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 0, true, false, true));
        }
    }

    /** Copy title progress when Forge replaces a player entity after death or dimension clone. */
    public static void copyTo(ServerPlayer original, ServerPlayer replacement) {
        if (original == null || replacement == null) return;
        CompoundTag source = original.getPersistentData();
        if (source.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            replacement.getPersistentData().put(ROOT_KEY, source.getCompound(ROOT_KEY).copy());
        } else {
            replacement.getPersistentData().remove(ROOT_KEY);
        }
        applyDisplayName(replacement);
    }
}
