package com.worldsbeyond.core;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;

/** Applies the magical damage carried by an optional-mod grip inlay. */
public final class DungeonsCombatHandleMagic {
    private DungeonsCombatHandleMagic() {}

    public static void apply(ServerPlayer attacker, LivingEntity target, ItemStack weapon,
                             float originalDamage) {
        if (attacker == null || target == null || weapon == null || weapon.isEmpty()
            || !weapon.hasTag()) return;

        String gripId = weapon.getTag().getString(DungeonsCombatPartItem.GRIP_MATERIAL_TAG);
        DungeonsCombatHandleRules.GripSpec grip = DungeonsCombatHandleRules.byId(gripId);
        if (grip == null) return;

        float base = Math.max(0.0F, originalDamage);
        float bonus = Math.max(0.5F, Math.min(2.5F, 0.35F + base * grip.damageScale()));
        if (!target.hurt(attacker.damageSources().magic(), bonus)) return;

        switch (grip.element()) {
            case "fire" -> target.setSecondsOnFire(2);
            case "ice", "earth", "water" ->
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, true, true, true));
            case "lightning", "holy", "radiance" ->
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, true, true, true));
            case "blood" ->
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 20, 0, true, true, true));
            case "nature", "poison" ->
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 30, 0, true, true, true));
            case "ender", "void", "arcane" ->
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 0, true, true, true));
            case "evocation" ->
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, true, true, true));
            default -> { }
        }
    }
}
