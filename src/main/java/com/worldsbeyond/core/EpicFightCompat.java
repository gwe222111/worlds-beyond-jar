package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.entity.eventlistener.PlayerEventListener.EventType;

import java.util.UUID;

/**
 * Optional Epic Fight 1.20.1 adapter.
 *
 * This class is loaded reflectively only when Epic Fight is installed, so
 * Worlds Beyond can still run without Epic Fight on the runtime classpath.
 * Divine Path modifiers are attached to Epic Fight's own player damage events;
 * they do not add weapon styles, skills, animations, or movesets.
 */
public final class EpicFightCompat {
    private static final UUID DIVINE_ATTACK_MODIFIER =
        UUID.fromString("6b7e0f6a-6b5c-4c64-8a4d-8a6e2e8e1001");
    private static final UUID DIVINE_DEFENSE_MODIFIER =
        UUID.fromString("6b7e0f6a-6b5c-4c64-8a4d-8a6e2e8e1002");

    private EpicFightCompat() {}

    public static void bootstrap() {
        MinecraftForge.EVENT_BUS.addListener(EpicFightCompat::onPlayerTick);
    }

    private static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
            || !(event.player instanceof ServerPlayer player)
            || player.level().isClientSide()
            || player.tickCount % 20 != 0) {
            return;
        }

        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) return;

        // Re-registering with the same UUID replaces the previous listener.
        // This also handles the capability becoming available after login.
        patch.getEventListener().addEventListener(
            EventType.MODIFY_DAMAGE_EVENT,
            DIVINE_ATTACK_MODIFIER,
            damageEvent -> {
                float multiplier = 1.0F;
                if (DivineSkillTree.hasNode(player, "combat_edge")) multiplier += 0.08F;
                if (DivineSkillTree.hasNode(player, "combat_flow")) multiplier += 0.07F;
                if (DivineSkillTree.hasNode(player, "warrior_heart")) multiplier *= 1.05F;
                int combatRanks = DivineSkillTree.passiveRanks(player, DivineSkillTree.Branch.COMBAT);
                int combatMastery = DivineSkillTree.masteryTierForRanks(combatRanks);
                multiplier *= 1.0F + Math.min(0.10F, combatRanks * 0.01F)
                    + combatMastery * 0.01F;
                if (DivineProgress.hasPatron(player)) {
                    multiplier *= DivineProgress.strengthDamageMultiplier(
                        DivineProgress.getAttributeValue(player, DivineProgress.Attribute.STRENGTH));
                    multiplier *= DivineProgress.agilityDamageMultiplier(
                        DivineProgress.getAttributeValue(player, DivineProgress.Attribute.AGILITY));
                    multiplier *= DivineProgress.patronPhysicalDamageMultiplier(
                        DivineProgress.getPatronFocus(player), DivineProgress.getPathLevel(player));
                }
                // Holding the awakened relic channels a small extra bonus into Epic Fight hits.
                multiplier *= 1.0F + DivineArtifactSystem.getHeldArtifactTier(player) * 0.0075F;
                // Keep the combined node, attribute and relic bonuses below +40%.
                multiplier = Math.min(1.40F, multiplier);
                if (multiplier > 1.0F) {
                    damageEvent.attachValueModifier(ValueModifier.multiplier(multiplier));
                }
            },
            0
        );

        patch.getEventListener().addEventListener(
            EventType.TAKE_DAMAGE_EVENT_HURT,
            DIVINE_DEFENSE_MODIFIER,
            damageEvent -> {
                float multiplier = 1.0F;
                if (DivineSkillTree.hasNode(player, "divine_guard")) multiplier *= 0.92F;
                if (DivineSkillTree.hasNode(player, "unyielding_soul")) multiplier *= 0.93F;
                if (DivineSkillTree.hasNode(player, "bastion_skin")) multiplier *= 0.95F;
                if (DivineSkillTree.hasNode(player, "last_stand")
                    && player.getHealth() <= player.getMaxHealth() * 0.30F) {
                    multiplier *= 0.88F;
                }
                if (DivineSkillTree.hasNode(player, "evasive_instinct") && player.isSprinting()) {
                    multiplier *= 0.94F;
                }
                int defenseRanks = DivineSkillTree.passiveRanks(player, DivineSkillTree.Branch.DEFENSE);
                int defenseMastery = DivineSkillTree.masteryTierForRanks(defenseRanks);
                multiplier *= 1.0F - Math.min(0.08F, defenseRanks * 0.008F)
                    - defenseMastery * 0.01F;
                if (DivineProgress.hasPatron(player)) {
                    multiplier *= DivineProgress.physiqueDamageTakenMultiplier(
                        DivineProgress.getAttributeValue(player, DivineProgress.Attribute.PHYSIQUE));
                    multiplier *= DivineProgress.patronDamageTakenMultiplier(
                        DivineProgress.getPatronFocus(player), DivineProgress.getPathLevel(player));
                }
                multiplier *= 1.0F - DivineArtifactSystem.getHeldArtifactTier(player) * 0.005F;
                // Keep stacked defenses meaningful without allowing damage to become zero.
                multiplier = Math.max(0.55F, multiplier);
                if (multiplier < 1.0F) {
                    damageEvent.attachValueModifier(ValueModifier.multiplier(multiplier));
                }
            },
            0
        );
    }
}
